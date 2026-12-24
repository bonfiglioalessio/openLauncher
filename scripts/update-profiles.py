#!/usr/bin/env python3
"""Regenerate Baseline Profile and Startup Profile HRF rules from compiled release classes.

Usage:
    ./gradlew --no-daemon :app:transformReleaseClassesWithAsm
    python3 scripts/update-profiles.py

Or simply:
    just update-profiles
"""

from pathlib import Path
import os
import struct
import sys

REPO_ROOT = Path(__file__).resolve().parent.parent
CLASSES_ROOT = REPO_ROOT / "app/build/intermediates/classes/release/transformReleaseClassesWithAsm/dirs"
STARTUP_OUT = REPO_ROOT / "app/src/main/baselineProfiles/startup-prof.txt"
BASELINE_OUT = REPO_ROOT / "app/src/main/baseline-prof.txt"
PREFIX = "io/github/bonfiglioalessio/openlauncher/"

STARTUP_PREFIXES = [
    PREFIX + "OpenLauncherApp",
    PREFIX + "Hilt_OpenLauncherApp",
    PREFIX + "DaggerOpenLauncherApp_HiltComponents_SingletonC",
    PREFIX + "OpenLauncherApp_HiltComponents",
    PREFIX + "MainActivity",
    PREFIX + "Hilt_MainActivity",
    PREFIX + "ui/theme/",
    PREFIX + "di/AppModule",
    PREFIX + "data/db/OpenLauncherDatabase",
    PREFIX + "data/db/FavoriteDao",
    PREFIX + "data/db/FolderDao",
    PREFIX + "data/db/HomeShortcutDao",
    PREFIX + "data/db/TodoTaskDao",
    PREFIX + "data/repository/PrefsRepository",
    PREFIX + "data/repository/HomePrefs",
    PREFIX + "data/repository/RootUiPrefs",
    PREFIX + "data/repository/AppRepository",
    PREFIX + "data/model/AppInfo",
    PREFIX + "data/model/AppIndex",
    PREFIX + "data/model/HomeEntry",
    PREFIX + "data/model/RailEntry",
    PREFIX + "data/model/AlphabetListRow",
    PREFIX + "util/AppIconCache",
    PREFIX + "util/WallpaperContrast",
    PREFIX + "util/AppLocale",
    PREFIX + "util/AppFontHelper",
    PREFIX + "util/ClockFontHelper",
    PREFIX + "ui/home/HomeViewModel",
    PREFIX + "ui/home/HomeUiMode",
    PREFIX + "ui/home/HomeScreen",
    PREFIX + "ui/components/ClockBatteryHeader",
    PREFIX + "ui/components/AppRow",
    PREFIX + "ui/components/NiagaraWaveRail",
]

BASELINE_EXTRA_PREFIXES = [
    PREFIX + "data/db/SearchHistoryDao",
    PREFIX + "data/repository/HomeFolderRepository",
    PREFIX + "data/repository/HomeShortcutRepository",
    PREFIX + "data/model/FavoriteApp",
    PREFIX + "data/model/HomeFolder",
    PREFIX + "data/model/FolderApp",
    PREFIX + "data/model/HomeShortcut",
    PREFIX + "data/model/QuickChip",
    PREFIX + "data/model/QuickButtonAction",
    PREFIX + "data/model/StoredHomeWidget",
    PREFIX + "data/model/TodoTask",
    PREFIX + "data/notification/NotificationPreviewStore",
    PREFIX + "data/notification/AppNotificationPreview",
    PREFIX + "data/notification/HubNotificationItem",
    PREFIX + "data/media/MediaPlaybackMonitor",
    PREFIX + "data/media/MediaPlaybackState",
    PREFIX + "data/widget/HomeWidgetHostManager",
    PREFIX + "data/widget/OpenLauncherAppWidgetHostView",
    PREFIX + "util/BuiltInOutlineIcons",
    PREFIX + "util/IconPackManager",
    PREFIX + "util/LoadedIconPack",
    PREFIX + "util/AppLauncher",
    PREFIX + "util/HomeBoundarySwipeController",
    PREFIX + "util/HomeIconTransitionHost",
    PREFIX + "util/Extensions",
    PREFIX + "ui/home/HomeModals",
    PREFIX + "ui/home/AlphabetOverlay",
    PREFIX + "ui/home/SearchOverlay",
    PREFIX + "ui/home/HomeSearchLayer",
    PREFIX + "ui/components/InlineNotifications",
    PREFIX + "ui/components/FolderRow",
    PREFIX + "ui/components/HomeShortcutRow",
    PREFIX + "ui/components/HomeWidgetCarousel",
    PREFIX + "ui/components/HomeGlanceSection",
    PREFIX + "ui/components/MediaPlayerWidget",
    PREFIX + "ui/components/QuickChipsRow",
    PREFIX + "ui/components/QuickActionButton",
    PREFIX + "ui/components/InWindowBottomSheet",
    PREFIX + "ui/components/InWindowPopup",
    PREFIX + "ui/components/AppActionModal",
    PREFIX + "ui/components/NiagaraBottomSheet",
    PREFIX + "ui/settings/SettingsScreen",
]


def parse_class_methods(path: Path) -> list[tuple[str, str]]:
    """Parse non-abstract, non-native method (name, descriptor) pairs from a JVM .class file."""
    data = path.read_bytes()
    pos = 8  # skip magic, minor, major
    (cp_count,) = struct.unpack_from(">H", data, pos)
    pos += 2
    cp: list[str | None] = [None] * cp_count
    i = 1
    while i < cp_count:
        tag = data[pos]
        pos += 1
        if tag == 1:  # Utf8
            (length,) = struct.unpack_from(">H", data, pos)
            pos += 2
            cp[i] = data[pos : pos + length].decode("utf-8", errors="replace")
            pos += length
        elif tag in (3, 4, 9, 10, 11, 12, 17, 18):
            pos += 4
        elif tag in (5, 6):
            pos += 8
            i += 1
        elif tag in (7, 8, 16, 19, 20):
            pos += 2
        elif tag == 15:
            pos += 3
        else:
            raise ValueError(f"Unknown constant pool tag {tag} in {path}")
        i += 1

    pos += 6  # access_flags, this_class, super_class
    (iface_count,) = struct.unpack_from(">H", data, pos)
    pos += 2 + 2 * iface_count

    (fields_count,) = struct.unpack_from(">H", data, pos)
    pos += 2
    for _ in range(fields_count):
        pos += 6
        (attr_count,) = struct.unpack_from(">H", data, pos)
        pos += 2
        for _ in range(attr_count):
            pos += 2
            (attr_len,) = struct.unpack_from(">I", data, pos)
            pos += 4 + attr_len

    (methods_count,) = struct.unpack_from(">H", data, pos)
    pos += 2
    methods: list[tuple[str, str]] = []
    for _ in range(methods_count):
        acc, name_idx, desc_idx, attr_count = struct.unpack_from(">HHHH", data, pos)
        pos += 8
        for _ in range(attr_count):
            pos += 2
            (attr_len,) = struct.unpack_from(">I", data, pos)
            pos += 4 + attr_len
        # Skip abstract (0x0400) and native (0x0100) methods.
        if not (acc & 0x0500):
            name = cp[name_idx]
            desc = cp[desc_idx]
            if name and desc:
                methods.append((name, desc))
    return methods


def matches_any(cls: str, prefixes: list[str]) -> bool:
    for skip in ("$FragmentC", "$ViewWithFragmentC", "$ViewC", "Test", "Preview"):
        if (
            skip in cls
            and cls != "data/notification/NotificationPreviewStore"
            and "NotificationPreview" not in cls
            and "FolderPreview" not in cls
        ):
            return False
    for prefix in prefixes:
        if (
            cls == prefix
            or cls.startswith(prefix + "$")
            or cls.startswith(prefix + "Kt")
            or cls.startswith(prefix + "_")
        ):
            return True
        if prefix.endswith("/") and cls.startswith(prefix):
            return True
    return False


def main() -> int:
    if not CLASSES_ROOT.is_dir():
        print(
            f"Error: {CLASSES_ROOT} not found.\n"
            "Run './gradlew --no-daemon :app:transformReleaseClassesWithAsm' first (or 'just update-profiles').",
            file=sys.stderr,
        )
        return 1

    all_classes: dict[str, Path] = {}
    for root, _, files in os.walk(CLASSES_ROOT):
        for filename in files:
            if not filename.endswith(".class"):
                continue
            full = Path(root) / filename
            rel = full.relative_to(CLASSES_ROOT).as_posix()
            if rel.startswith(PREFIX):
                all_classes[rel[:-6]] = full

    if not all_classes:
        print(f"Error: no classes under {PREFIX} found in {CLASSES_ROOT}", file=sys.stderr)
        return 1

    startup_classes = sorted(c for c in all_classes if matches_any(c, STARTUP_PREFIXES))
    baseline_classes = sorted(
        c for c in all_classes if matches_any(c, STARTUP_PREFIXES + BASELINE_EXTRA_PREFIXES)
    )
    startup_set = set(startup_classes)

    startup_lines = [
        "# Startup Profile for OpenLauncher",
        "# Exact descriptors for cold-start classes so R8 packs them together in classes.dex.",
        "",
    ]
    for cls in startup_classes:
        startup_lines.append(f"L{cls};")
        for name, desc in sorted(parse_class_methods(all_classes[cls])):
            startup_lines.append(f"SL{cls};->{name}{desc}")

    baseline_lines = [
        "# Baseline Profile for OpenLauncher",
        "# Exact descriptors covering cold start, Home, A-Z wave scrubbing, Search, sheets, and Settings.",
        "",
    ]
    for cls in baseline_classes:
        flags = "HSPL" if cls in startup_set else "HPL"
        baseline_lines.append(f"L{cls};")
        for name, desc in sorted(parse_class_methods(all_classes[cls])):
            baseline_lines.append(f"{flags}{cls};->{name}{desc}")

    STARTUP_OUT.parent.mkdir(parents=True, exist_ok=True)
    BASELINE_OUT.parent.mkdir(parents=True, exist_ok=True)
    STARTUP_OUT.write_text("\n".join(startup_lines) + "\n", encoding="utf-8")
    BASELINE_OUT.write_text("\n".join(baseline_lines) + "\n", encoding="utf-8")

    print(f"startup-prof.txt: {len(startup_classes)} classes, {len(startup_lines)} lines")
    print(f"baseline-prof.txt: {len(baseline_classes)} classes, {len(baseline_lines)} lines")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
