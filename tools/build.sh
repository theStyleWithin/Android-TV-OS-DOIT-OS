#!/usr/bin/env bash
# Build DOIT-OS for the SHIELD TV (foster, userdebug) on a Linux computer.
#
# This only builds. It never flashes or unlocks anything and never talks to a
# device. It never installs packages and never uses sudo.

usage() {
    cat <<'USAGE'
Usage: tools/build.sh [options]

  --dir PATH        Where the Android source goes (default: ~/android/lineage)
  --branch NAME     DOIT-OS branch to build (default: main)
  --check           Only check this computer, then stop
  --no-sync         Do not download source updates; build what is there
  --refetch-drivers Download NVIDIA's driver files again
  --sync-jobs N     Downloads at once while syncing (default: 4)
  --build-jobs N    Compile jobs at once (default: the build system decides)
  --force           Carry on even if disk space or memory looks too small
  -h, --help        Show this help

The first run downloads well over a hundred GB and can take many hours.
USAGE
}

say()  { printf '\n==> %s\n' "$*"; }
note() { printf '    %s\n' "$*"; }
warn() { printf 'WARNING: %s\n' "$*" >&2; }
die()  { printf 'STOPPED: %s\n' "$*" >&2; exit 1; }

tree="$HOME/android/lineage"
branch=main
check_only=0
sync=1
refetch=0
force=0
sync_jobs=4
build_jobs=

need_value() { [ -n "${2:-}" ] || die "$1 needs a value."; }
need_number() { [[ "$2" =~ ^[1-9][0-9]*$ ]] || die "$1 needs a number, such as 4."; }

while [ $# -gt 0 ]; do
    case "$1" in
        --dir)             need_value "$@"; tree=$2; shift ;;
        --branch)          need_value "$@"; branch=$2; shift ;;
        --check)           check_only=1 ;;
        --no-sync)         sync=0 ;;
        --refetch-drivers) refetch=1 ;;
        --sync-jobs)       need_value "$@"; need_number "$1" "$2"; sync_jobs=$2; shift ;;
        --build-jobs)      need_value "$@"; need_number "$1" "$2"; build_jobs=$2; shift ;;
        --force)           force=1 ;;
        -h|--help)         usage; exit 0 ;;
        *)                 usage >&2; die "Unknown option: $1" ;;
    esac
    shift
done

script_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd) || die "Cannot find this script's folder."
manifest_source="$script_dir/../manifests/doitos.xml"
lineage_url=https://github.com/LineageOS/android.git
lineage_branch=lineage-22.2
doitos_url=https://github.com/theStyleWithin/Android-TV-OS-DOIT-OS

[[ "$branch" =~ ^[A-Za-z0-9][A-Za-z0-9._/-]*$ ]] || die "That branch name has characters this script does not accept: $branch"
[[ "$tree" = /* ]] || tree="$PWD/$tree"
[[ "$tree" != *[[:space:]]* ]] || die "Android cannot be built in a folder with spaces in its path: $tree"
[ -f "$manifest_source" ] || die "Cannot find manifests/doitos.xml. Run this script from inside a copy of DOIT-OS."
[ "$(id -u)" != 0 ] || warn "You are running as root. Use your normal account instead."

# repo is often put in ~/bin, which is not always on the PATH.
[ -d "$HOME/bin" ] && PATH="$PATH:$HOME/bin"

# ---- checks ---------------------------------------------------------------

problems=0
problem() { printf 'MISSING: %s\n' "$*" >&2; problems=$((problems + 1)); }
# Size problems can be overridden with --force.
too_small() {
    if [ "$force" = 1 ]; then warn "$*"; else problem "$* (use --force to try anyway)"; fi
}

# command:Arch package:Debian or Ubuntu package
tools="
git:git:git
git-lfs:git-lfs:git-lfs
repo:repo:repo
curl:curl:curl
wget:wget:wget
python:python:python-is-python3
gcc:base-devel:build-essential
make:base-devel:build-essential
patch:base-devel:patch
bc:bc:bc
bison:base-devel:bison
flex:base-devel:flex
gpg:gnupg:gnupg
gperf:gperf:gperf
rsync:rsync:rsync
zip:zip:zip
unzip:unzip:unzip
xz:xz:xz-utils
zstd:zstd:zstd
lz4:lz4:lz4
unlz4:lz4:lz4
lzop:lzop:lzop
brotli:brotli:brotli
7z:7zip:p7zip-full
simg2img:android-tools:android-sdk-libsparse-utils
ar:base-devel:binutils
file:file:file
xxd:tinyxxd:xxd
fdtput:dtc:device-tree-compiler
llvm-objdump:llvm:llvm
identify:imagemagick:imagemagick
convert:imagemagick:imagemagick
protoc:protobuf:protobuf-compiler
xsltproc:libxslt:xsltproc
xmllint:libxml2:libxml2-utils
pngcrush:pngcrush:pngcrush
mksquashfs:squashfs-tools:squashfs-tools
mkfs.erofs:erofs-utils:erofs-utils
"

# Libraries have no command to look for, so ask the package manager.
arch_libs="base-devel lib32-gcc-libs lib32-glibc lib32-readline lib32-zlib libelf gnutls sdl12-compat openssl zlib ncurses python-protobuf"
debian_libs="g++-multilib gcc-multilib lib32readline-dev lib32z1-dev libdw-dev libelf-dev libgnutls28-dev libsdl1.2-dev libssl-dev zlib1g-dev python3-protobuf kmod"

family=other
if command -v pacman >/dev/null 2>&1; then
    family=arch
elif command -v apt-get >/dev/null 2>&1; then
    family=debian
fi

check_tools() {
    local entry cmd arch_pkg deb_pkg wanted=() lib
    for entry in $tools; do
        IFS=: read -r cmd arch_pkg deb_pkg <<<"$entry"
        command -v "$cmd" >/dev/null 2>&1 && continue
        problem "the '$cmd' command"
        case "$family" in
            arch)   wanted+=("$arch_pkg") ;;
            debian) wanted+=("$deb_pkg") ;;
        esac
    done

    case "$family" in
        arch)
            # 'pacman -T' only reads; it prints the packages that are not there.
            # shellcheck disable=SC2086
            for lib in $(pacman -T $arch_libs 2>/dev/null); do
                problem "the '$lib' package"
                wanted+=("$lib")
            done
            ;;
        debian)
            for lib in $debian_libs; do
                dpkg -s "$lib" >/dev/null 2>&1 && continue
                problem "the '$lib' package"
                wanted+=("$lib")
            done
            ;;
    esac

    [ ${#wanted[@]} -eq 0 ] && return
    local list
    list=$(printf '%s\n' "${wanted[@]}" | sort -u | tr '\n' ' ')
    echo
    echo "Install these yourself, then run this script again:"
    if [ "$family" = arch ]; then
        note "sudo pacman -S --needed $list"
        note "The lib32- packages need the [multilib] section turned on in /etc/pacman.conf."
    else
        note "sudo apt install $list"
    fi
    if [[ " $list " == *" repo "* ]]; then
        note "If there is no 'repo' package, see 'Install the repo command' in:"
        note "https://wiki.lineageos.org/devices/foster/build/"
    fi
}

check_git_setup() {
    command -v git >/dev/null 2>&1 || return
    if [ -z "$(git config --global user.name)" ] || [ -z "$(git config --global user.email)" ]; then
        problem "a git name and email (repo needs them). Set them with:"
        note 'git config --global user.name "Your Name"'
        note 'git config --global user.email "you@example.com"'
    fi
    if command -v git-lfs >/dev/null 2>&1 && [ -z "$(git config --get filter.lfs.smudge)" ]; then
        problem "git-lfs setup. Run once: git lfs install"
    fi
}

check_computer() {
    [ "$(uname -s)" = Linux ] || die "This script is for Linux."
    [ "$(uname -m)" = x86_64 ] || die "Android needs a 64-bit Intel or AMD computer to build."

    local existing=$tree fstype free_gb ram_gb swap_gb
    while [ ! -e "$existing" ]; do existing=$(dirname "$existing"); done

    fstype=$(stat -f -c %T "$existing" 2>/dev/null)
    case "$fstype" in
        ntfs*|exfat|msdos|vfat|fuseblk)
            problem "a Linux disk format. $existing is on '$fstype', which cannot hold the Android source." ;;
    esac

    free_gb=$(df -Pk "$existing" | awk 'NR==2 {print int($4 / 1048576)}')
    ram_gb=$(awk '/^MemTotal:/ {print int($2 / 1048576 + 0.5)}' /proc/meminfo)
    swap_gb=$(awk '/^SwapTotal:/ {print int($2 / 1048576 + 0.5)}' /proc/meminfo)
    note "Free disk space: ${free_gb} GB. Memory: ${ram_gb} GB. Swap: ${swap_gb} GB."

    if [ -d "$tree/.repo" ]; then
        # The source is already using space, so less free space is needed.
        [ "$free_gb" -ge 50 ] || too_small "Only ${free_gb} GB free next to the existing source; a build needs much more."
        [ "$free_gb" -lt 50 ] || [ "$free_gb" -ge 150 ] || warn "${free_gb} GB free may run out during the build."
    else
        [ "$free_gb" -ge 300 ] || too_small "Only ${free_gb} GB free. LineageOS asks for 400 GB."
        [ "$free_gb" -lt 300 ] || [ "$free_gb" -ge 400 ] || warn "LineageOS asks for 400 GB free; you have ${free_gb} GB."
    fi

    [ "$ram_gb" -ge 16 ] || too_small "Only ${ram_gb} GB of memory."
    if [ "$ram_gb" -lt 64 ]; then
        warn "LineageOS asks for 64 GB of memory. With ${ram_gb} GB the build is slower and can run out."
        [ $((ram_gb + swap_gb)) -ge 48 ] || warn "Turn on zram or add swap, or use --build-jobs 4."
    fi
}

say "Checking this computer"
check_computer
check_tools
check_git_setup
[ "$problems" -eq 0 ] || die "$problems thing(s) to fix, listed above. Nothing was downloaded or changed."
note "Checks passed."
[ "$check_only" = 0 ] || exit 0

# ---- source ---------------------------------------------------------------

# Ask GitHub before a very long download whether the branch is really there.
git ls-remote --exit-code --heads "$doitos_url" "refs/heads/$branch" >/dev/null 2>&1 ||
    die "Cannot find the branch '$branch' at $doitos_url. Check the name, that it has been pushed, and your internet."

mkdir -p "$tree" || die "Cannot create $tree"
cd "$tree" || die "Cannot open $tree"

if [ -d .repo/manifests ]; then
    current=$(git -C .repo/manifests config --get branch.default.merge 2>/dev/null)
    current=${current#refs/heads/}
    if [ -n "$current" ] && [ "$current" != "$lineage_branch" ]; then
        die "$tree already holds $current, not $lineage_branch. Choose another folder with --dir."
    fi
fi

if [ "$sync" = 1 ] || [ ! -f build/envsetup.sh ]; then
    say "Setting up $lineage_branch in $tree"
    repo init -u "$lineage_url" -b "$lineage_branch" --git-lfs --no-clone-bundle ||
        die "'repo init' failed. The messages above say why."
fi

say "Adding DOIT-OS (branch $branch)"
mkdir -p .repo/local_manifests || die "Cannot create .repo/local_manifests"
sed "s|revision=\"[^\"]*\"|revision=\"$branch\"|" "$manifest_source" >.repo/local_manifests/doitos.xml ||
    die "Cannot write the DOIT-OS manifest."
note "DOIT-OS is downloaded from GitHub. Changes only on this computer are not in the build."

sync_source() {
    say "Downloading the source (long the first time; safe to run again if it stops)"
    repo sync -c -j "$sync_jobs" --no-clone-bundle --no-tags ||
        die "'repo sync' failed. Run this script again; it carries on where it stopped. If it keeps failing, try --sync-jobs 2."
}

if [ "$sync" = 1 ] || [ ! -f build/envsetup.sh ]; then
    sync_source
elif [ ! -d vendor/extra ]; then
    die "DOIT-OS has not been downloaded yet. Run without --no-sync."
else
    warn "--no-sync builds what is already downloaded; a new --branch is not fetched."
fi

# ---- device files and drivers ----------------------------------------------

# The product layer refuses these; clear them in case the shell has them set.
unset WITH_GMS WITH_SU WITH_ADB_INSECURE
if command -v ccache >/dev/null 2>&1; then
    export USE_CCACHE=1
    CCACHE_EXEC=$(command -v ccache)
    export CCACHE_EXEC
fi

# Android's setup script expects a plain shell: no 'set -e' or 'set -u' here.
# shellcheck source=/dev/null
source build/envsetup.sh || die "Could not load build/envsetup.sh"

say "Getting the foster device files"
# The first time, this can fail because the driver files are not there yet.
# The LineageOS guide says to fetch them and then run it again.
breakfast foster userdebug || warn "breakfast did not finish. This is expected before the driver files are there."
cd "$tree" || die "Cannot open $tree"

extract=device/nvidia/foster/extract-files.sh
[ -f "$extract" ] || die "The foster device files did not download ($extract is missing). See the messages above."

# Changes when LineageOS changes which driver files it wants.
driver_list() {
    cat device/nvidia/*/extract/{sources.txt,file.list,patches.sh} 2>/dev/null | cksum
}

marker=vendor/nvidia/.doitos-drivers
if [ "$refetch" = 0 ] && [ -f "$marker" ] && [ "$(cat "$marker")" = "$(driver_list)" ]; then
    say "Driver files are already there (use --refetch-drivers to download them again)"
else
    say "Downloading the driver files from NVIDIA and others (several GB)"
    note "LineageOS's script for foster downloads them itself. No SHIELD is needed."
    rm -f "$marker"
    # NVIDIA's files are unpacked in a temporary folder. Keep it on the build
    # disk, because /tmp is often held in memory and is too small.
    mkdir -p "$tree/.doitos-tmp" || die "Cannot create a temporary folder."
    # 'download' means: fetch from the web, never from a device.
    (cd "$(dirname "$extract")" && TMPDIR="$tree/.doitos-tmp" ./extract-files.sh download) ||
        die "Getting the driver files failed. The lines marked X above show what is missing. A download may have failed; run again."
    mkdir -p vendor/nvidia && driver_list >"$marker"
fi

# ---- build ----------------------------------------------------------------

say "Preparing foster userdebug"
breakfast foster userdebug || die "breakfast failed. The messages above say why."
cd "$tree" || die "Cannot open $tree"

say "Building (this takes hours)"
if [ -n "$build_jobs" ]; then
    m -j "$build_jobs" bacon
else
    brunch foster userdebug
fi || die "The build failed. Look for the first 'error:' or 'FAILED:' line above. If memory ran out, use --build-jobs 4."

out="${OUT:-$tree/out/target/product/foster}"
zips=("$out"/lineage-*-foster.zip)
[ -e "${zips[0]}" ] || die "The build ended but there is no zip in $out."

say "The build finished"
note "Files are in: $out"
for f in "${zips[@]}" "$out/recovery.img"; do
    [ -e "$f" ] && note "$f"
done
note "It is signed with public test keys and has not been tried on a SHIELD."
note "Nothing was flashed. Flashing erases the device: read docs/FLASHING.md first."
