{
  stdenv,
  jdk25,
  gradle_9,
  lib,
  makeWrapper,
}:

let
  jdk = jdk25;
  gradle = gradle_9;

  plugins = [
    "authOidc"
    "files"
    "calendar"
  ];

  pluginBuildTasks = lib.concatMapStringsSep " " (p: ":${p}:pluginBundle") plugins;

  pluginInstallLines = lib.concatMapStringsSep "\n" (p: ''
    cp -r plugins/${p}/build/polycloud-plugin/${p} $out/share/polycloud/plugins/
  '') plugins;
in
stdenv.mkDerivation (finalAttrs: {
  pname = "polycloud";
  version = "0.0.1-SNAPSHOT";

  src = lib.fileset.toSource {
    root = ../../..;
    fileset = lib.fileset.gitTracked ../../..;
  };

  nativeBuildInputs = [
    gradle
    jdk
    makeWrapper
  ];

  mitmCache = gradle.fetchDeps {
    pkg = finalAttrs.finalPackage;
    data = ./deps.json;
  };

  gradleFlags = [
    "-Porg.gradle.java.installations.paths=${jdk}"
    "-Porg.gradle.java.installations.auto-detect=false"
    "-Porg.gradle.java.installations.auto-download=false"
  ];

  gradleBuildTask = ":core:bootJar ${pluginBuildTasks}";

  installPhase = ''
    runHook preInstall

    mkdir -p $out/share/polycloud/app $out/share/polycloud/plugins

    # Spring's default JarLauncher (see core's bootJar manifest) can't be
    # extended with external classpath entries, so explode the fat jar
    # and assemble the classpath ourselves instead of using `-jar`.
    bootJar=$(readlink -f core/build/libs/core-${finalAttrs.version}.jar)
    (cd $out/share/polycloud/app && ${jdk}/bin/jar xf "$bootJar")
    startClass=$(sed -n 's/^Start-Class: *//p' $out/share/polycloud/app/META-INF/MANIFEST.MF | tr -d '\r')

    ${pluginInstallLines}

    # Flat classpath until core loads plugin bundles itself.
    pluginClasspath=""
    for dir in $out/share/polycloud/plugins/*; do
      pluginClasspath="$pluginClasspath:$dir/*:$dir/lib/*"
    done

    makeWrapper ${jdk}/bin/java $out/bin/polycloud \
      --add-flags "-cp $out/share/polycloud/app/BOOT-INF/classes:$out/share/polycloud/app/BOOT-INF/lib/*$pluginClasspath" \
      --add-flags "$startClass"

    runHook postInstall
  '';

  meta.mainProgram = "polycloud";
})
