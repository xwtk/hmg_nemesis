#!/bin/bash
# Host only. Compiles the porter with porter/test and runs the unit tests that exit non-zero on a failure
# (RefCheckTest, LearnHintTest, LearnPartTest, InnerClashTest, MemberPairTest, ClassHeadTest, ResIdTest). JAVA_LIBS as for
# tools/build_porter.sh.
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
P=$ROOT/porter
J=${JAVA_LIBS:-/usr/share/java}
CP="$J/smali.jar:$J/baksmali.jar:$J/dexlib2.jar:$J/smali-util.jar:$P/lib/guava-27.1-android.jar:$P/lib/failureaccess-1.0.1.jar:$J/antlr3-runtime.jar:$J/stringtemplate.jar"
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT
javac --release 8 -Xlint:-options -nowarn -d "$W" -cp "$CP" "$P"/src/porter/*.java "$P"/test/RefCheckTest.java "$P"/test/LearnHintTest.java "$P"/test/LearnPartTest.java "$P"/test/InnerClashTest.java "$P"/test/MemberPairTest.java \
    "$P"/test/ClassHeadTest.java "$P"/test/ResIdTest.java
java -cp "$W:$CP" porter.RefCheckTest
java -cp "$W:$CP" porter.LearnHintTest
java -cp "$W:$CP" porter.LearnPartTest
java -cp "$W:$CP" porter.InnerClashTest
java -cp "$W:$CP" porter.MemberPairTest
java -cp "$W:$CP" porter.ClassHeadTest
java -cp "$W:$CP" porter.ResIdTest
