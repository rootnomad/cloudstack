//
// Licensed to the Apache Software Foundation (ASF) under one
// or more contributor license agreements.  See the NOTICE file
// distributed with this work for additional information
// regarding copyright ownership.  The ASF licenses this file
// to you under the Apache License, Version 2.0 (the
// "License"); you may not use this file except in compliance
// with the License.  You may obtain a copy of the License at
//
//   http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing,
// software distributed under the License is distributed on an
// "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
// KIND, either express or implied.  See the License for the
// specific language governing permissions and limitations
// under the License.
//

package com.cloud.agent.api;

import java.util.List;

public class ConfigureGpuMigCommand extends Command {

    private String busAddress;
    private boolean migEnabled;
    private List<String> profiles;

    protected ConfigureGpuMigCommand() {
    }

    public ConfigureGpuMigCommand(String busAddress, boolean migEnabled, List<String> profiles) {
        this.busAddress = busAddress;
        this.migEnabled = migEnabled;
        this.profiles = profiles;
    }

    public String getBusAddress() {
        return busAddress;
    }

    public boolean isMigEnabled() {
        return migEnabled;
    }

    public List<String> getProfiles() {
        return profiles;
    }

    @Override
    public boolean executeInSequence() {
        return true;
    }
}
