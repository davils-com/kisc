/*
 * Copyright 2026 Davils
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("kisc.base")
    id("kisc.dependency-locking")
    id("kisc.git-hooks")
    id("kisc.trivy")
    id("kisc.assurance")
    id("kisc.platform")
    id("kisc.testing")
    id("kisc.integration-testing")
    id("kisc.detekt")
    id("kisc.coverage")
    id("kisc.api-validation")
    id("kisc.docs")
    id("kisc.publish")
    id("kisc.archives")
    id("kisc.tool-classpaths")
}

kreate {
    assurance {
        advisories {
            configurations = setOf(
                "compileClasspath",
                "runtimeClasspath",
                "unitTestCompileClasspath",
                "unitTestRuntimeClasspath",
                "integrationTestCompileClasspath",
                "integrationTestRuntimeClasspath",
            )
        }
    }
}
