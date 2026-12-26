"""Check both apps' translations and the arguments passed to their format strings."""

import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
LANGUAGES = {"en": "values", "de": "values-de", "es": "values-es"}
# App name, Android settings, notification channels and system download messages.
ANDROID_ONLY = {
    "app_name", "model_download_title", "no_app", "stay_background", "stay_background_title",
    "stay_channel", "stay_unavailable", "turned_on",
}


def arguments(text):
    # Android uses %s and %d where the Swift catalog has %@ and %lld.
    matches = re.findall(r"%(?:(\d+)\$)?(?:ll)?([d@s])", text.replace("%%", ""))
    return sorted((int(position or i), "s" if kind == "@" else kind)
                  for i, (position, kind) in enumerate(matches, 1))


def android_strings(directory):
    xml = ET.parse(ROOT / "app/src/main/res" / directory / "strings.xml")
    return {entry.attrib["name"]: entry for entry in xml.getroot() if "name" in entry.attrib}


def forms(entry):
    if entry.tag == "plurals":
        return {part.attrib["quantity"]: part.text for part in entry}
    return {"text": entry.text}


def ios_forms(entry):
    variants = entry.get("variations", {}).get("plural", {"text": entry})
    return {form: part.get("stringUnit", {}) for form, part in variants.items()}


def check():
    catalog = json.loads((ROOT / "ios/Slopscanner/Resources/Localizable.xcstrings").read_text())["strings"]
    default = android_strings(LANGUAGES["en"])
    translated = {key for key, entry in default.items() if entry.get("translatable") != "false"}
    for key in sorted((default.keys() - ANDROID_ONLY) ^ catalog.keys()):
        yield f"{key} is missing from one app"
    for language, directory in LANGUAGES.items():
        local = android_strings(directory)
        if language != "en":
            for key in sorted(translated ^ local.keys()):
                yield f"Android {language} has a missing or unexpected translation for {key}"
        for key, original in default.items():
            english = forms(original)
            expected = arguments(english.get("other", english.get("text")) or "")
            values = forms(local.get(key, original))
            required = {"text"}
            if original.tag == "plurals":
                required = {"one", "many", "other"} if language == "es" else {"one", "other"}
            if values.keys() != required:
                yield f"Android {language} has missing or unexpected forms for {key}"
            for form, value in values.items():
                if not value or not value.strip() or arguments(value) != expected:
                    yield f"Android {language} has an empty value or incorrect arguments for {key} ({form})"
            if key not in catalog:
                continue
            swift = catalog[key].get("localizations", {}).get(language)
            if not swift:
                yield f"iOS {language} lacks {key}"
                continue
            other = ios_forms(swift)
            if other.keys() != required:
                yield f"iOS {language} has missing or unexpected forms for {key}"
            for form, unit in other.items():
                value = unit.get("value", "")
                if unit.get("state") != "translated" or not value.strip() or arguments(value) != expected:
                    yield f"iOS {language} has a missing translation or incorrect arguments for {key} ({form})"


if __name__ == "__main__":
    errors = list(check())
    if errors:
        sys.exit("\n".join(errors))
    print("Android and iOS translations checked for " + ", ".join(LANGUAGES))
