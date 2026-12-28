package me.polynom.polycloud.gradle

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.jvm.toolchain.JavaLauncher
import org.gradle.workers.WorkAction
import org.gradle.workers.WorkParameters
import org.gradle.workers.WorkerExecutor
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.nio.file.Files
import java.util.spi.ToolProvider
import java.util.zip.ZipFile
import javax.inject.Inject

/**
 * Fails if code shipped in core or a plugin bundle needs a JDK module that the jlinked runtime of the Nix package
 * does not contain. jdeps cannot see modules that are only loaded as service providers, those are listed by hand.
 *
 * jdeps resolves the module graph of modular jars and fails on requires it cannot find, so their classes are
 * analysed without module-info as plain classes instead.
 */
abstract class CheckJreModules : DefaultTask() {
    @get:InputFiles
    @get:Classpath
    abstract val classpath: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val modulesFile: RegularFileProperty

    @get:Nested
    abstract val launcher: Property<JavaLauncher>

    @get:OutputFile
    abstract val report: RegularFileProperty

    @get:Inject
    abstract val workerExecutor: WorkerExecutor

    @TaskAction
    fun check() {
        val jars =
            classpath.files.flatMap { file ->
                if (file.isDirectory && file.walk().none { it.extension == "class" }) {
                    file.walk().filter { it.extension == "jar" }.toList()
                } else {
                    listOf(file)
                }
            }
        val queue =
            workerExecutor.processIsolation {
                forkOptions.executable = launcher.get().executablePath.asFile.absolutePath
            }
        queue.submit(Jdeps::class.java) {
            inputs.set(jars.map { it.absolutePath })
            modulesFile.set(this@CheckJreModules.modulesFile)
            report.set(this@CheckJreModules.report)
            releaseVersion.set(
                launcher
                    .get()
                    .metadata.languageVersion
                    .asInt(),
            )
        }
        queue.await()
    }

    interface JdepsParameters : WorkParameters {
        val inputs: ListProperty<String>
        val modulesFile: RegularFileProperty
        val report: RegularFileProperty
        val releaseVersion: Property<Int>
    }

    abstract class Jdeps : WorkAction<JdepsParameters> {
        override fun execute() {
            val jdeps = ToolProvider.findFirst("jdeps").orElseThrow { IllegalStateException("The toolchain has no jdeps") }
            val listed = Regex("\"([\\w.]+)\"").findAll(parameters.modulesFile.get().asFile.readText()).map { it.groupValues[1] }.toSet()
            val required = parameters.inputs.get().associateWith { modulesOf(jdeps, it) }

            parameters.report.get().asFile.writeText(
                required.entries.joinToString("\n") { (input, modules) -> "${File(input).name}: ${modules.sorted().joinToString(" ")}" },
            )

            val missing =
                required
                    .flatMap { (input, modules) -> (modules - listed).map { it to File(input).name } }
                    .groupBy({ it.first }, { it.second })
            check(missing.isEmpty()) {
                "The JRE of the Nix package lacks modules, add them to ${parameters.modulesFile.get().asFile}:\n" +
                    missing.entries.joinToString("\n") { (module, users) -> "  $module, needed by ${users.distinct().sorted().joinToString()}" }
            }
        }

        private fun modulesOf(
            jdeps: ToolProvider,
            input: String,
        ): Set<String> {
            val file = File(input)
            if (file.isFile && isModular(file)) {
                val classes = Files.createTempDirectory("jdeps").toFile()
                try {
                    extractClasses(file, classes)
                    return runJdeps(jdeps, classes.absolutePath)
                } finally {
                    classes.deleteRecursively()
                }
            }
            return runJdeps(jdeps, input)
        }

        private fun isModular(jar: File) = ZipFile(jar).use { zip -> zip.entries().asSequence().any { it.name.endsWith("module-info.class") } }

        private fun extractClasses(
            jar: File,
            into: File,
        ) {
            ZipFile(jar).use { zip ->
                zip
                    .entries()
                    .asSequence()
                    .filter { !it.isDirectory && it.name.endsWith(".class") && !it.name.endsWith("module-info.class") }
                    .forEach { entry ->
                        val target = into.resolve(entry.name)
                        target.parentFile.mkdirs()
                        zip.getInputStream(entry).use { input -> target.outputStream().use { input.copyTo(it) } }
                    }
            }
        }

        private fun runJdeps(
            jdeps: ToolProvider,
            input: String,
        ): Set<String> {
            val out = StringWriter()
            val err = StringWriter()
            val args = arrayOf("-summary", "--multi-release", parameters.releaseVersion.get().toString(), "--ignore-missing-deps", input)
            val status = jdeps.run(PrintWriter(out), PrintWriter(err), *args)
            check(status == 0) { "jdeps failed for $input:\n$err$out" }
            return Regex("-> ((?:java|jdk)\\.[\\w.]+)").findAll(out.toString()).map { it.groupValues[1] }.toSet()
        }
    }
}
