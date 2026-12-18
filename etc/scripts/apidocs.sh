#!/bin/bash

"$(dirname "$0")"/../../mvnw -U -V -B clean install javadoc:jar -Ppre-release -Pstaging -pl :apidocs -am -DskipTests