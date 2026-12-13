#!/usr/bin/env bash
# Download every Fabric port's Gradle dependencies into GRADLE_USER_HOME without compiling, for the
# cloud environment's setup script (scripts/cloud-setup.sh). Maven Central answers bursts of requests
# from the shared cloud address with 429 Too Many Requests, so failed downloads are retried.
#
# Usage: scripts/warm-gradle-cache.sh [seconds]
# Stops starting new work once the time budget (default 180 s) is spent and kills a build that runs
# past it: the environment snapshot is kept only when setup finishes in about five minutes.
# Base builds come first and the GameTest add-on variants (-PwithX) after them, so a cut-off loses the
# least. Always exits 0; what was downloaded stays cached either way.
set -uo pipefail
repo_root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$repo_root"
budget="${1:-180}"
deadline=$(( $(date +%s) + budget ))
init_script="$repo_root/scripts/gradle/warm-dependencies.init.gradle"
log_dir="${TMPDIR:-/tmp}/mystcraft2-warm-gradle"
mkdir -p "$log_dir"

# "<project dir> <flags>": the Fabric builds and the flag sets AGENTS.md runs GameTests with.
targets=(
    "mods/fluidphysics"
    "mods/mystcraft/fabric"
    "mods/jurassicraft/fabric"
    "mods/advancedgenetics/fabric"
    "mods/agricraft/fabric"
    "mods/gridwright/fabric"
    "mods/buildcraft/fabric"
    "mods/mekanism/fabric"
    "mods/projecte/fabric"
    "mods/extremereactors/fabric"
    "mods/icbm_port"
    "mods/metalrender"
    "mods/mystcraft/fabric -PwithItemAlchemy -PwithProjectE"
    "mods/jurassicraft/fabric -PwithJade -PwithEmi -PwithItemAlchemy -PwithProjectE"
    "mods/agricraft/fabric -PwithEmi -PwithJei -PwithRei -PwithJade -PwithWthit"
    "mods/gridwright/fabric -PwithEmi -PwithJei -PwithRei"
    "mods/mekanism/fabric -PwithJade -PwithWthit -PwithComputerCraft -PwithJei -PwithTrinkets -PwithGender -PwithFluxNetworks"
    "mods/mekanism/fabric -PwithPortingLib -PwithCraftTweaker"
    "mods/projecte/fabric -PwithMekanism -PwithPortingLib -PwithTrinkets"
    "mods/extremereactors/fabric -PwithCompat -PwithMekanism"
    "mods/icbm_port -PwithEmi -PwithJei -PwithRei"
)

index=0
for target in "${targets[@]}"; do
    index=$((index + 1))
    read -r -a words <<<"$target"
    project_dir="${words[0]}"
    flags=("${words[@]:1}")
    log="$log_dir/$index.log"
    for attempt in 1 2 3; do
        remaining=$(( deadline - $(date +%s) ))
        if (( remaining < 15 )); then
            echo "warm-gradle-cache: time budget spent; stopped before: $target"
            break 2
        fi
        start=$(date +%s)
        timeout --kill-after=15 "$remaining" ./scripts/gradle.sh -p "$project_dir" --daemon --quiet \
            --init-script "$init_script" "${flags[@]}" warmDependencies >"$log" 2>&1
        status=$?
        if (( status == 0 )) && ! grep -q 'warmDependencies failure' "$log"; then
            echo "warm-gradle-cache: $target: ok ($(( $(date +%s) - start ))s)"
            continue 2
        fi
        if (( status == 124 || status == 137 )); then
            echo "warm-gradle-cache: time budget spent during: $target"
            break 2
        fi
        if ! grep -qE ' 429 |Too Many Requests|Could not (GET|HEAD|download)|Connection reset|timed out' "$log"; then
            echo "warm-gradle-cache: $target: failed (exit $status), see $log"
            continue 2
        fi
        echo "warm-gradle-cache: $target: attempt $attempt had download failures, retrying"
        sleep 10
    done
    echo "warm-gradle-cache: $target: downloads still failing after 3 attempts, see $log"
done

./scripts/gradle.sh --stop >/dev/null 2>&1 || true
exit 0
