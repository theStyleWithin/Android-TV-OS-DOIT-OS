# Rewritten from Alias Maker (Apache 2.0, theStyleWithin) for DOIT OS. See NOTICE.
# DOIT terminal setup for bash. The terminal's system bashrc loads this at its end; it only does
# anything in a shell someone is typing in. It changes the prompt and adds one-word commands, the
# typo helper and the seat belts. To keep your own prompt: DOIT_KEEP_PROMPT=1 in ~/.bashrc.
[[ $- == *i* ]] || return 0
[ -n "${__doit_ready-}" ] && return 0
command -v doit >/dev/null 2>&1 && command -v python3 >/dev/null 2>&1 || return 0
__doit_ready=1
__doit_shortcuts="${XDG_CONFIG_HOME:-$HOME/.config}/doit/shortcuts.bash"
[ -r "$__doit_shortcuts" ] && . "$__doit_shortcuts"

# Seat belts: these ask before common commands that install, remove, update or wipe. "command rm x" skips one.
# ("function name" so that an alias of the same name can't break the definition.)
__doit_guard() {
    if command -v doit >/dev/null 2>&1 && command -v python3 >/dev/null 2>&1; then
        command doit --guard -- "$@"
    else
        echo "doit isn't there any more, so this one runs without a seat belt." >&2
        command "$@"
    fi
}
function pkg { __doit_guard pkg "$@"; }
function apt { __doit_guard apt "$@"; }
function apt-get { __doit_guard apt-get "$@"; }
function dpkg { __doit_guard dpkg "$@"; }
function pip { __doit_guard pip "$@"; }
function pip3 { __doit_guard pip3 "$@"; }
function rm { __doit_guard rm "$@"; }
function rmdir { __doit_guard rmdir "$@"; }
function adb { __doit_guard adb "$@"; }
function fastboot { __doit_guard fastboot "$@"; }
function termux-reset { __doit_guard termux-reset "$@"; }
function termux-restore { __doit_guard termux-restore "$@"; }
# Only for programs that are there, so "command not found" still works for the others.
for __doit_name in dd su shred blkdiscard sm recovery reboot busybox toybox sudo truncate npm \
    mkfs mkfs.ext4 mkfs.vfat mkfs.exfat mkfs.f2fs \
    mke2fs make_f2fs mkswap wipefs wipe fdisk sfdisk cfdisk sgdisk parted flash_image; do
    type -P "$__doit_name" >/dev/null && eval "function $__doit_name { __doit_guard $__doit_name \"\$@\"; }"
done
unset __doit_name
# git and find only go through the seat belt for the uses that delete things.
function git { case " $* " in *" clean "*|*" reset "*) __doit_guard git "$@";; *) command git "$@";; esac; }
function find { case " $* " in *" -delete "*|*" -exec "*|*" -execdir "*|*" -ok "*) __doit_guard find "$@";; *) command find "$@";; esac; }

# Typo helper. Exit code 3 from doit means "nothing to say": then the previous helper answers.
if declare -F command_not_found_handle >/dev/null; then
    eval "__doit_previous_not_found() $(declare -f command_not_found_handle | tail -n +2)"
fi
command_not_found_handle() {
    if [ -r "$__doit_shortcuts" ]; then   # a command made a moment ago
        . "$__doit_shortcuts"
        if declare -F -- "$1" >/dev/null; then "$@"; return $?; fi
    fi
    if command -v doit >/dev/null 2>&1; then
        command doit --not-found -- "$@" >&2
        [ $? -eq 3 ] || return 127
    fi
    if declare -F __doit_previous_not_found >/dev/null; then
        __doit_previous_not_found "$@"
    else
        printf '%s: command not found. Try: doit search <words>\n' "$1" >&2
    fi
    return 127
}

# The prompt: Let'sdostuff~ (the folder follows), with a red arrow after a command that failed.
__doit_before() { if [ "$?" -eq 0 ]; then __doit_mark=$'\e[35;1m'; else __doit_mark=$'\e[31;1m'; fi; }
__doit_after() {
    [ -n "${DOIT_KEEP_PROMPT-}" ] && return 0
    PS1="\\[\\e[96;1m\\]Let'sdostuff\\w\\[\\e[0m\\] \\[\${__doit_mark}\\]❯\\[\\e[0m\\] "
}
__doit_mark=$'\e[35;1m'
if [[ "$(declare -p PROMPT_COMMAND 2>/dev/null)" == "declare -a"* ]]; then
    PROMPT_COMMAND=(__doit_before "${PROMPT_COMMAND[@]}" __doit_after)
else
    __doit_old="${PROMPT_COMMAND-}"
    while [[ "$__doit_old" == *[\;[:space:]] ]]; do __doit_old="${__doit_old%?}"; done
    PROMPT_COMMAND="__doit_before${__doit_old:+; $__doit_old}; __doit_after"
    unset __doit_old
fi

[ -n "${DOIT_QUIET-}" ] || printf "DOIT terminal. New here? Type: doit menu\n"
