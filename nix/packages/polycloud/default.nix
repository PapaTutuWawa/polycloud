{
  stdenv,
  jdk25_headless,
  jre25_minimal,
  gradle_9,
  lib,
  callPackage,
  symlinkJoin,
  makeBinaryWrapper,
}:

let
  jdk = jdk25_headless;

  # core:jreModulesCheck checks this list against jdeps on CI.
  jreModules = lib.importJSON ./jre-modules.json;

  jre =
    (jre25_minimal.override {
      inherit jdk;
      jdkOnBuild = jdk;
      modules = jreModules;
    }).overrideAttrs
      (_: {
        # jre.nix runs jlink without size options; the CDS archive replaces the one jlink drops.
        buildPhase = ''
          runHook preBuild

          jlink --module-path ${jdk}/lib/openjdk/jmods \
            --add-modules ${lib.concatStringsSep "," jreModules} \
            --strip-debug --no-header-files --no-man-pages --compress zip-6 \
            --generate-cds-archive \
            --output $out

          runHook postBuild
        '';
      });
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
    # Only what Gradle reads, so that editing other files doesn't rebuild the package.
    fileset = lib.fileset.intersection (lib.fileset.gitTracked ../../..) (
      lib.fileset.unions [
        ../../../build.gradle.kts
        ../../../settings.gradle.kts
        ../../../gradle.properties
        ../../../gradle
        ../../../build-logic
        ../../../core
        ../../../plugins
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

    tests.plugins = callPackage ./test-plugins.nix { polycloud = finalAttrs.finalPackage; };

    plugins = lib.genAttrs pluginIds (
      id:
      finalAttrs.finalPackage.${outputName id}
      // {
        pluginId = id;
        manifest = manifests.${id};
      }
    );

    withPlugins = import ./with-plugins.nix {
      inherit lib symlinkJoin makeBinaryWrapper;
      core = finalAttrs.finalPackage;
      inherit (finalAttrs.finalPackage) plugins;
    };
  };

  meta = {
    description = "Self-hosted cloud built from plugins; use withPlugins to get a runnable server";
    platforms = lib.platforms.linux;
  };
})
