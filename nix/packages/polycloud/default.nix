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
    fileset = lib.fileset.difference (lib.fileset.gitTracked ../../..) (
      lib.fileset.unions [
        ../../../nix
        ../../../flake.nix
        ../../../flake.lock
      ]
    );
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

    mkdir -p $out/share/polycloud/plugins
    install -Dm444 core/build/libs/core-${finalAttrs.version}.jar $out/share/polycloud/core.jar

    ${pluginInstallLines}

    makeWrapper ${jdk}/bin/java $out/bin/polycloud \
      --add-flags "-jar $out/share/polycloud/core.jar" \
      --add-flags "--polycloud.plugins.dir=$out/share/polycloud/plugins"

    runHook postInstall
  '';

  meta.mainProgram = "polycloud";
})
