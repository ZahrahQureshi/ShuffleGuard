# ShuffleGuard build targets. Delegates to Maven Wrapper.
# On Windows: run these via 'make' if GNU Make is installed,
# or call mvnw.cmd directly.

.PHONY: test phase env-report clean

test:
	mvnw.cmd test

# Usage: make phase N=01
phase:
	mvnw.cmd compile exec:java -Dexec.mainClass="shuffleguard.experiments.Phase$(N)" -Dexec.classpathScope=runtime

env-report:
	mvnw.cmd compile exec:java -Dexec.mainClass="shuffleguard.experiments.EnvReport" -Dexec.classpathScope=runtime

clean:
	mvnw.cmd clean
