# Each target that shows in `make help` has "## " after it, then one line
# saying what it does. `make` on its own runs `help`.

.DEFAULT_GOAL := help

# The Gradle targets source scripts/common.sh for the JDK, which needs bash.
SHELL := /bin/bash

.PHONY: help test build push push-quick logs push-mux-local grant-secure-settings revoke-secure-settings

help: ## this help message
	@grep -E '^[a-zA-Z0-9_-]+:.*## ' $(MAKEFILE_LIST) \
		| sed -E 's/^([a-zA-Z0-9_-]+):.*## (.*)$$/\1\t\2/' \
		| awk -F '\t' '{ name[NR] = $$1; text[NR] = $$2; if (length($$1) > w) w = length($$1) } \
			END { for (i = 1; i <= NR; i++) printf "  %-*s  %s\n", w, name[i], text[i] }'

test: ## run the unit tests (no tablet needed)
	source scripts/common.sh && ./gradlew :app:testDebugUnitTest

build: ## build the debug APK (no tablet needed)
	source scripts/common.sh && ./gradlew :app:assembleDebug

push: ## test, build, install on boox, start app (a failed test stops it)
	scripts/run-on-tablet.sh

push-quick: ## the same as push, without the unit tests
	scripts/run-on-tablet.sh --skip-tests

logs: ## show the launcher's last crash on boox
	scripts/show-crash.sh

push-mux-local: ## copy local/mux.local.yaml to the launcher on boox, restart app
	scripts/push-mux-local.sh

grant-secure-settings: ## let the launcher turn wireless debugging on and off (once per install)
	scripts/grant-secure-settings.sh

revoke-secure-settings: ## take that permission away again
	scripts/grant-secure-settings.sh --revoke
