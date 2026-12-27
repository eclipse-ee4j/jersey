#!/bin/bash -xe

export DEBUG=true

mvn -V -U -B -e clean install -DskipSBOM
