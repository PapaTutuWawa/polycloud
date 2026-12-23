{
  description = "polycloud dev environment";

  inputs = {
    # Nixpkgs
    nixpkgs = {
      url = "github:nixos/nixpkgs?ref=nixos-unstable";
    };
    # Use pre-commit-hooks to run linters/checks etc.
    pre-commit-hooks = {
      url = "github:cachix/git-hooks.nix";
      inputs.nixpkgs.follows = "nixpkgs";
      inputs.flake-compat.follows = "";
    };
  };

  outputs =
    {
      self,
      nixpkgs,
      pre-commit-hooks,
      ...
    }:
    {
      checks = builtins.mapAttrs (system: pkgs: {
        pre-commit-check = pre-commit-hooks.lib.${system}.run {
          src = ./.;
          hooks = {
            # Format nix files
            nixfmt.enable = true;
            # Don't accidentally commit merge conflits
            check-merge-conflicts.enable = true;
            mixed-line-endings.enable = true;
          };
        };
      }) nixpkgs.legacyPackages;

      overlays.default = final: prev: {
        polycloud = final.callPackage ./nix/packages/polycloud { };
      };

      packages = builtins.mapAttrs (
        system: pkgs:
        let
          polycloud = pkgs.callPackage ./nix/packages/polycloud { };
        in
        {
          inherit polycloud;
          # Every shipped plugin except the stub login, which is only for development.
          default = polycloud.withPlugins (p: builtins.attrValues (removeAttrs p [ "stubAuth" ]));
        }
      ) nixpkgs.legacyPackages;

      devShells = builtins.mapAttrs (system: pkgs: {
        default = pkgs.callPackage ./nix/shell.nix {
          pre-commit = self.checks.${system}.pre-commit-check;
        };
      }) nixpkgs.legacyPackages;
    };
}
