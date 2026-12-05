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

package com.davils.kisc.core.fixture

import com.davils.kisc.core.activity.Activity
import com.davils.kisc.core.activity.activity

internal val editing: Activity = activity {
    details = "Editing core-switch-01.cfg"
    state = "Project datacenter-fra"
}

internal val reviewing: Activity = activity {
    details = "Reviewing edge-router.cfg"
    state = "Project datacenter-fra"
}

internal val debugging: Activity = activity {
    details = "Debugging spine-02.cfg"
}
