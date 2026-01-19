#!/usr/bin/env bash
set -euo pipefail

mvn -pl people-tests -am verify

if [[ -f "people-tests/target/site/jacoco-aggregate/jacoco.csv" ]]; then
  mkdir -p target/site/jacoco-aggregate
  cp people-tests/target/site/jacoco-aggregate/jacoco.csv target/site/jacoco-aggregate/jacoco.csv
  if [[ -d "people-tests/target/site/jacoco-aggregate" ]]; then
    cp -R people-tests/target/site/jacoco-aggregate target/site/jacoco-aggregate >/dev/null 2>&1 || true
  fi
fi

report="people-tests/target/site/jacoco-aggregate/jacoco.csv"
if [[ ! -f "$report" ]]; then
  report="target/site/jacoco-aggregate/jacoco.csv"
fi
echo "JaCoCo coverage summary:"
if [[ -f "$report" ]] && [[ "$(tail -n +2 "$report" | wc -l | tr -d ' ')" != "0" ]]; then
  awk -F, 'NR==1{next} {inst_missed+=$4; inst_covered+=$5; branch_missed+=$6; branch_covered+=$7; line_missed+=$8; line_covered+=$9; method_missed+=$12; method_covered+=$13} END {inst_total=inst_missed+inst_covered; branch_total=branch_missed+branch_covered; line_total=line_missed+line_covered; method_total=method_missed+method_covered; inst_pct=inst_total?100*inst_covered/inst_total:0; branch_pct=branch_total?100*branch_covered/branch_total:0; line_pct=line_total?100*line_covered/line_total:0; method_pct=method_total?100*method_covered/method_total:0; printf "  Instructions: %.2f%% (%d/%d)\n", inst_pct, inst_covered, inst_total; printf "  Branches: %.2f%% (%d/%d)\n", branch_pct, branch_covered, branch_total; printf "  Lines: %.2f%% (%d/%d)\n", line_pct, line_covered, line_total; printf "  Methods: %.2f%% (%d/%d)\n", method_pct, method_covered, method_total }' "$report"
else
  if command -v rg >/dev/null 2>&1; then
    reports=$(rg --files -g 'jacoco.csv' .)
  else
    reports=$(find . -name jacoco.csv -type f 2>/dev/null)
  fi
  if [[ -n "$reports" ]]; then
    awk -F, 'NR==1{next} {inst_missed+=$4; inst_covered+=$5; branch_missed+=$6; branch_covered+=$7; line_missed+=$8; line_covered+=$9; method_missed+=$12; method_covered+=$13} END {inst_total=inst_missed+inst_covered; branch_total=branch_missed+branch_covered; line_total=line_missed+line_covered; method_total=method_missed+method_covered; inst_pct=inst_total?100*inst_covered/inst_total:0; branch_pct=branch_total?100*branch_covered/branch_total:0; line_pct=line_total?100*line_covered/line_total:0; method_pct=method_total?100*method_covered/method_total:0; printf "  Instructions: %.2f%% (%d/%d)\n", inst_pct, inst_covered, inst_total; printf "  Branches: %.2f%% (%d/%d)\n", branch_pct, branch_covered, branch_total; printf "  Lines: %.2f%% (%d/%d)\n", line_pct, line_covered, line_total; printf "  Methods: %.2f%% (%d/%d)\n", method_pct, method_covered, method_total }' $reports
  else
    echo "  No JaCoCo CSV reports found."
  fi
fi
