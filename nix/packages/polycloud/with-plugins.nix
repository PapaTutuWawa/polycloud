# polycloud.withPlugins (p: [ p.files p.calendar ]) builds a runnable server with exactly the selected
# plugins and the plugins they require. Plugins come from `plugins`, or are any derivations with
# `pluginId` and `manifest` (the bundle's plugin.json) attributes laid out like a plugin output.
{
  lib,
  symlinkJoin,
  makeBinaryWrapper,
  core,
  plugins,
}:

selector:
let
  coreVersion = lib.head (lib.splitString "-" core.version);

  requiredDependencies =
    plugin: lib.filter (dependency: !dependency.optional) plugin.manifest.dependencies;

  resolve =
    plugin: dependency:
    plugins.${dependency.id}
      or (throw "polycloud plugin ${plugin.pluginId} requires plugin ${dependency.id}, which does not exist");

  selected = map (item: item.plugin) (
    builtins.genericClosure {
      startSet = map (plugin: {
        key = plugin.pluginId;
        inherit plugin;
      }) (selector plugins);
      operator =
        { plugin, ... }:
        map (dependency: {
          key = dependency.id;
          plugin = resolve plugin dependency;
        }) (requiredDependencies plugin);
    }
  );

  # Only exact versions are checked here; PF4J checks version ranges again at startup.
  checkCompatible =
    plugin:
    let
      requires = plugin.manifest.requires;
    in
    lib.throwIf (builtins.match "[0-9.]+" requires != null && requires != coreVersion)
      "polycloud plugin ${plugin.pluginId} requires core ${requires}, but core is ${core.version}"
      plugin;
in
symlinkJoin {
  name = "polycloud-${core.version}";
  paths = map checkCompatible selected;
  nativeBuildInputs = [ makeBinaryWrapper ];

  postBuild = ''
    mkdir -p $out/share/polycloud/plugins
    makeWrapper ${core.jre}/bin/java $out/bin/polycloud \
      --add-flags "-jar ${core}/share/polycloud/core.jar" \
      --add-flags "--polycloud.plugins.dir=$out/share/polycloud/plugins"
  '';

  passthru = {
    inherit core;
    plugins = selected;
  };

  meta = core.meta // {
    description = "Polycloud server with the plugins ${
      lib.concatMapStringsSep ", " (p: p.pluginId) selected
    }";
    mainProgram = "polycloud";
  };
}
