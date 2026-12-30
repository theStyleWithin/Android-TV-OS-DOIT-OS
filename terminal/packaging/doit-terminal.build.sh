# Rewritten from Alias Maker (Apache 2.0, theStyleWithin) for DOIT OS. See NOTICE.
# DRAFT termux-packages recipe: never built. Goes in packages/doit-terminal/build.sh of our own
# copy of termux-packages, with this terminal/ folder copied beside it as "files/".
# termux-packages is a separate project; check each variable against its current wiki first.
TERMUX_PKG_HOMEPAGE=https://github.com/theStyleWithin/Alias-maker
TERMUX_PKG_DESCRIPTION="DOIT terminal command layer: doit, typo helper and seat belts"
TERMUX_PKG_LICENSE="Apache-2.0"
TERMUX_PKG_MAINTAINER="DOIT-OS"
TERMUX_PKG_VERSION=0.1
TERMUX_PKG_DEPENDS="bash, python"
TERMUX_PKG_PLATFORM_INDEPENDENT=true
TERMUX_PKG_SKIP_SRC_EXTRACT=true

termux_step_make_install() {
	bash "$TERMUX_PKG_BUILDER_DIR/files/packaging/install.sh" "$TERMUX_PREFIX" "$TERMUX_APP_PACKAGE"
}
