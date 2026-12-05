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
    id("kisc.serialization-library")
}

kreate {
    project {
        description = "Discord Rich Presence over the local Discord IPC for the JVM: activities with buttons, " +
            "parties and secrets, join and spectate interactions, reconnects with backoff, rate limits, meters, " +
            "spans and health in kollect and events on konfetti topics."
    }
}

dependencies {
    api(libs.kore.core)
    api(libs.konnect.ipc.client)
    api(libs.kontinuity.core)
    api(libs.kontinuity.rate.limiter)
    api(libs.kollect.core)
    api(libs.konfetti.core)
    api(libs.kheck.api)
    api(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    api(libs.knot.platform)
    api(libs.knot.environment)
}

val testConfigurations: Set<String> = setOf("unitTestImplementation", "integrationTestImplementation")

configurations.matching { configuration -> configuration.name in testConfigurations }.configureEach {
    dependencies.add(project.dependencies.project(mapOf("path" to ":kisc-testing")))
    dependencies.add(project.dependencies.create(libs.kotlinx.coroutines.test.get()))
    dependencies.add(project.dependencies.create(libs.konfetti.testing.get()))
    dependencies.add(project.dependencies.create(libs.kheck.testing.get()))
    dependencies.add(project.dependencies.create(libs.konnect.testing.get()))
}

configurations.matching { configuration -> configuration.name == "integrationTestImplementation" }.configureEach {
    dependencies.add(project.dependencies.create(libs.konnect.ipc.server.get()))
}
