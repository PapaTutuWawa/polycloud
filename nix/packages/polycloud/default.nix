{
  stdenv,
  jdk25_headless,
  jre25_minimal,
  gradle_9,
  lib,
  symlinkJoin,
  makeWrapper,
}:

let
  jdk = jdk25_headless;

  # core:jreModulesCheck checks this list against jdeps on CI.
  jre = jre25_minimal.override {
    inherit jdk;
    jdkOnBuild = jdk;
    modules = lib.importJSON ./jre-modules.json;
  };
  gradle = gradle_9;

  manifests = lib.mapAttrs' (
    file: _: lib.nameValuePair (lib.removeSuffix ".json" file) (lib.importJSON ./manifests/${file})
  ) (builtins.readDir ./manifests);

  pluginIds = builtins.attrNames manifests;

  outputName = id: "plugin_${id}";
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

  # out only holds core; every plugin bundle is its own output so that a selection of plugins
  # only pulls the selected ones into a closure.
  outputs = [ "out" ] ++ map outputName pluginIds;

  nativeBuildInputs = [
    gradle
    jdk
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

  gradleBuildTask = ":core:bootJar pluginBundles";

  installPhase = ''
    runHook preInstall

    install -Dm444 core/build/libs/core-${finalAttrs.version}.jar $out/share/polycloud/core.jar

    ${lib.concatMapStrings (id: ''
      mkdir -p ''$${outputName id}/share/polycloud/plugins
      cp -r plugins/${id}/build/polycloud-plugin/${id} ''$${outputName id}/share/polycloud/plugins/
    '') pluginIds}

    runHook postInstall
  '';

  # No output may refer to a plugin output, otherwise unselected plugins would end up in closures.
  disallowedReferences = map outputName pluginIds;

  passthru = {
    inherit jre;

    plugins = lib.genAttrs pluginIds (
      id:
      finalAttrs.finalPackage.${outputName id}
      // {
        pluginId = id;
        manifest = manifests.${id};
      }
    );

    withPlugins = import ./with-plugins.nix {
      inherit lib symlinkJoin makeWrapper;
      core = finalAttrs.finalPackage;
      inherit (finalAttrs.finalPackage) plugins;
    };
  };

  meta = {
    description = "Self-hosted cloud built from plugins; use withPlugins to get a runnable server";
    platforms = lib.platforms.linux;
  };
})
