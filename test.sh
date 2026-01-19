#!/usr/bin/env bash
set -euo pipefail

mvn -pl people-tests -am test
