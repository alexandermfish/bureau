export PATH := $(if $(JAVA_HOME),$(JAVA_HOME)/bin:)${PATH}
DB ?= .bureau/bureau.db
MAVEN := .bureau/apache-maven-3.9.11/bin/mvn
MVN := $(MAVEN) -q -Dmaven.repo.local=$(CURDIR)/.bureau/m2
JAVA := java --enable-native-access=ALL-UNNAMED -cp "target/classes:$$(cat target/classpath)"

.PHONY: build serve test import
build: $(MAVEN)
	$(MVN) process-classes

$(MAVEN):
	mkdir -p .bureau
	curl -fsSL -o .bureau/maven.tar.gz https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.11/apache-maven-3.9.11-bin.tar.gz
	echo "bcfe4fe305c962ace56ac7b5fc7a08b87d5abd8b7e89027ab251069faebee516b0ded8961445d6d91ec1985dfe30f8153268843c89aa392733d1a3ec956c9978  .bureau/maven.tar.gz" | sha512sum -c -
	tar -xzf .bureau/maven.tar.gz -C .bureau

serve: build
	$(JAVA) bureau.Server "--bureau.db=$(DB)"

import: build
	$(JAVA) bureau.RunStore "$(DB)" "$(FILE)"

test: $(MAVEN)
	$(MVN) test
