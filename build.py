#!/usr/bin/env python3
"""Compile VocabularySpire for Java 8 using locally installed game dependencies."""

import argparse
import json
import os
from pathlib import Path, PurePosixPath
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parent
RESOURCES = ROOT / "src/main/resources"
SCENE_ART = {"lesson.jpg", "root10.jpg", "opening.jpg", "revival-choice.jpg"}
TESTS = ("Regression022", "Compatibility022", "GuideUi025", "Revival024", "ScopeExport027", "NewRun028", "Regression029", "Regression030", "TriggerNoticeTests", "HookTests")


def run(java, arguments, cwd=ROOT):
    subprocess.run([java, *arguments], cwd=cwd, check=True)


def compile_java(args, sources, destination, classpath):
    destination.mkdir(parents=True, exist_ok=True)
    run(args.java, [
        "-jar", str(args.ecj_jar), "-8", "-encoding", "UTF-8", "-warn:none",
        "-classpath", os.pathsep.join(map(str, classpath)), "-d", str(destination),
        *map(str, sorted(sources.rglob("*.java"))),
    ])


def copy_workshop_resources(source, output):
    existing = set(output.namelist())
    with zipfile.ZipFile(source) as workshop:
        metadata = json.loads(workshop.read("ModTheSpire.json"))
        if metadata.get("modid") != "VocabularySpire" or metadata.get("version") not in {"0.16.26", "0.16.29", "0.16.30", "0.16.31", "0.16.32", "0.16.33", "0.16.34", "0.16.35", "0.16.36", "0.16.37", "0.16.38", "0.16.39"}:
            raise ValueError("Expected a VocabularySpire Workshop JAR")
        for name in sorted(set(workshop.namelist())):
            path = PurePosixPath(name)
            if name not in existing and path.parent.as_posix() == "vocabularyspire/images" and path.name in SCENE_ART:
                output.writestr(name, workshop.read(name))
                existing.add(name)
            elif name not in existing and path.parts[:2] == ("vocabularyspire", "exams") and ".." not in path.parts and path.suffix in {".tsv", ".txt", ".md"}:
                output.writestr(name, workshop.read(name))
                existing.add(name)


def package(classes, target, workshop_jar):
    with zipfile.ZipFile(target, "w", zipfile.ZIP_DEFLATED) as output:
        for entry in sorted(classes.rglob("*.class")):
            if int.from_bytes(entry.read_bytes()[6:8], "big") != 52:
                raise ValueError("Java 8 bytecode expected: " + str(entry))
            output.write(entry, entry.relative_to(classes).as_posix())
        for entry in sorted(RESOURCES.rglob("*")):
            if entry.is_file():
                output.write(entry, entry.relative_to(RESOURCES).as_posix())
        if workshop_jar:
            copy_workshop_resources(workshop_jar, output)


def verify(args, temporary, jar, dependencies):
    signatures = temporary / "signatures"
    tests = temporary / "tests"
    compile_java(args, ROOT / "src/compileOnly/java", signatures, dependencies)
    test_dependencies = [jar, signatures, *dependencies]
    compile_java(args, ROOT / "src/test/java", tests, test_dependencies)
    runtime = os.pathsep.join(map(str, [tests, *test_dependencies, ROOT / "src/test/resources", ROOT / "docs"]))
    for name in TESTS:
        print("Running " + name, flush=True)
        run(args.test_java or args.java, [
            "-Dfile.encoding=UTF-8", "-Djava.awt.headless=true",
            "-cp", runtime, "vocabularyspire." + name,
        ], cwd=temporary)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("game-jar", "basemod-jar", "modthespire-jar", "ecj-jar"):
        parser.add_argument("--" + name, required=True, type=Path)
    parser.add_argument("--java", default="java", help="Java executable for ECJ (Java 17 or newer)")
    parser.add_argument("--test-java", help="Optional Java 8 executable for the headless tests")
    parser.add_argument("--workshop-resources", type=Path, help="Use resources from a local 0.16.26 Workshop JAR")
    parser.add_argument("--test", action="store_true")
    args = parser.parse_args()
    dependencies = [args.modthespire_jar.resolve(), args.basemod_jar.resolve(), args.game_jar.resolve()]
    missing = [str(path) for path in [args.ecj_jar, *dependencies] if not path.is_file()]
    if missing:
        parser.error("Missing required JAR: " + ", ".join(missing))
    args.ecj_jar = args.ecj_jar.resolve()
    dist = ROOT / "dist"
    dist.mkdir(exist_ok=True)
    target = dist / "VocabularySpire-0.16.41.jar"
    with tempfile.TemporaryDirectory(prefix="vocabularyspire-", dir=dist) as draft:
        temporary = Path(draft)
        classes = temporary / "classes"
        jar = temporary / target.name
        compile_java(args, ROOT / "src/main/java", classes, dependencies)
        package(classes, jar, args.workshop_resources)
        if args.test:
            verify(args, temporary, jar, dependencies)
        jar.replace(target)
    print(target)


if __name__ == "__main__":
    main()
