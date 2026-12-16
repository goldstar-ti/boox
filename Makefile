# Each target that shows in `make help` has "## " after it, then one line
# saying what it does. `make` on its own runs `help`.

.DEFAULT_GOAL := help

.PHONY: help push

help: ## list the targets and what each one does
	@grep -E '^[a-zA-Z0-9_-]+:.*## ' $(MAKEFILE_LIST) \
		| sed -E 's/^([a-zA-Z0-9_-]+):.*## (.*)$$/\1\t\2/' \
		| awk -F '\t' '{ name[NR] = $$1; text[NR] = $$2; if (length($$1) > w) w = length($$1) } \
			END { for (i = 1; i <= NR; i++) printf "  %-*s  %s\n", w, name[i], text[i] }'

push: ## build app, push to boox, start app on boox
	scripts/run-on-tablet.sh
