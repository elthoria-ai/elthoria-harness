#!/usr/bin/env python3
"""Probe a Kompile runtime's lib/ directory for capabilities an Elthoria distribution depends on.

The product chat policy is parsed by BOTH the Kompile CLI (the product session worker) and the
web chat harness (its nested kompile-cli-common), and both reject unknown policy fields. A field
may only be shipped when every parser of the targeted runtime understands it.

Usage: kompile_capabilities.py product-channels <kompile-lib-dir>   (exit 0 = supported)
"""
import io
import sys
import zipfile
from pathlib import Path

CHANNELS_CONFIG = "ai/kompile/cli/common/ProductChatPolicy$ChannelsConfig.class"
CHANNEL_INBOX = "ai/kompile/cli/common/chat/SessionChannelInbox.class"
HARNESS_CHANNEL_RUNTIME = "ai/kompile/channel/runtime/HarnessChannelService.class"


def _harness_entries(chat_jar: Path) -> set:
    """Class entries of the chat harness fat jar, including its nested BOOT-INF/lib jars."""
    names = set()
    with zipfile.ZipFile(chat_jar) as fat:
        for entry in fat.namelist():
            if entry.startswith("BOOT-INF/classes/"):
                names.add(entry[len("BOOT-INF/classes/"):])
            elif entry.startswith("BOOT-INF/lib/") and entry.endswith(".jar"):
                try:
                    with zipfile.ZipFile(io.BytesIO(fat.read(entry))) as nested:
                        names.update(nested.namelist())
                except zipfile.BadZipFile:
                    continue
    return names


def supports_product_channels(lib_dir: Path) -> bool:
    """True when the CLI and the web harness both accept `channels` and the harness serves channels."""
    cli_jar = lib_dir / "kompile-cli.jar"
    chat_jar = lib_dir / "kompile-chat-harness.jar"
    if not cli_jar.is_file() or not chat_jar.is_file():
        return False
    try:
        with zipfile.ZipFile(cli_jar) as cli:
            cli_ok = CHANNELS_CONFIG in set(cli.namelist())
        harness = _harness_entries(chat_jar)
    except (OSError, zipfile.BadZipFile):
        return False
    return cli_ok and {CHANNELS_CONFIG, CHANNEL_INBOX, HARNESS_CHANNEL_RUNTIME} <= harness


def main(argv: list) -> int:
    if len(argv) != 3 or argv[1] != "product-channels":
        print(__doc__.strip().splitlines()[-1], file=sys.stderr)
        return 2
    return 0 if supports_product_channels(Path(argv[2])) else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv))
