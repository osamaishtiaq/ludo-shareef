# Source this. Finds a JDK when none is on the PATH.
if [ -z "${JAVA_HOME:-}" ] && ! java -version >/dev/null 2>&1; then
  for jbr in "/Applications/Android Studio.app/Contents/jbr/Contents/Home" "$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home"; do
    [ -x "$jbr/bin/java" ] && export JAVA_HOME="$jbr" && break
  done
fi
