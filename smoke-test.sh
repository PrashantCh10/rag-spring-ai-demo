#!/usr/bin/env bash
# Smoke test for the running app (start it first with ./mvnw spring-boot:run).
# Asks the questions from the video and checks that each RAG answer uses the right policy section.
set -uo pipefail
BASE=${BASE:-http://localhost:8080}
fail=0

check() {
  local question=$1 expected_source=$2 expected_word=$3
  local out
  out=$(curl -s -m 300 -G "$BASE/ask" --data-urlencode "question=$question")
  if grep -q "$expected_source" <<<"$out" && grep -qiE "$expected_word" <<<"$out"; then
    echo "PASS  $question"
  else
    echo "FAIL  $question"; echo "      $out"; fail=1
  fi
}

NO_RETURN="(cannot|can't|can not|not) (be )?(returned|return|send|accept)|unable to"
check "Can I return a bag of coffee that I already opened?" "Section 3: Opened products" "$NO_RETURN"
check "I opened the coffee packet but did not like it. Can I send it back?" "Section 3: Opened products" "$NO_RETURN"
check "Money got debited twice for my order on UPI. What should I do?" "Section 4: Duplicate charges" "3 to 5|3-5"
check "Can I get cash for my gift card?" "Section 6: Gift cards" "cannot|can't|not be"

# Not in the policy: the assistant must say it doesn't know (no made-up answer)
out=$(curl -s -m 300 -G "$BASE/ask" --data-urlencode "question=Do you sell tea?")
if grep -qiE "don't know|do not know|not sure|support@steamline" <<<"$out"; then echo "PASS  Do you sell tea? (says it doesn't know)"; else echo "FAIL  Do you sell tea?"; echo "      $out"; fail=1; fi

exit $fail
