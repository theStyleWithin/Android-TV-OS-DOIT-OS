# Rewritten from Alias Maker (Apache 2.0, theStyleWithin) for DOIT OS. See NOTICE.
"""Whose account is this? Child accounts must not be able to replace the OS.

DOIT OS doesn't have child accounts yet, and nothing tells the terminal which kind of
account it is running in. So the answer is "unknown", and unknown is treated like a
child: it fails closed.

When the OS can answer, account_type() is the only place to change. The answer has to
come from the system: an environment variable, a setting or a file the account can
edit would let a child call themselves an adult, so none of those is read.
"""

ADULT, CHILD, UNKNOWN = "adult", "child", "unknown"


def account_type():
    return UNKNOWN


def may_replace_os():
    return account_type() == ADULT


def refusal():
    if account_type() == CHILD:
        return ("This is a child account, so it can't restart into recovery or replace the system.\n"
                "Ask a parent to do it from their own account.")
    return ("Not allowed from the terminal yet: DOIT OS can't tell it whether this is a child's\n"
            "account, so it treats it like one and leaves this to a parent. (What is missing is\n"
            "OS support, which is planned and not built.)")
