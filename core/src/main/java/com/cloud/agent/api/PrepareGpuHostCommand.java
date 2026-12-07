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

public class PrepareGpuHostCommand extends Command {

    public static final int PREP_WAIT_SECONDS = 35 * 60;

    private String hostGuid;
    private String hostName;
    private String prepScript;

    protected PrepareGpuHostCommand() {
    }

    public PrepareGpuHostCommand(String hostGuid, String hostName, String prepScript) {
        this.hostGuid = hostGuid;
        this.hostName = hostName;
        this.prepScript = prepScript;
        setWait(PREP_WAIT_SECONDS);
    }

    public String getHostGuid() {
        return hostGuid;
    }

    public String getHostName() {
        return hostName;
    }

    public String getPrepScript() {
        return prepScript;
    }

    @Override
    public boolean executeInSequence() {
        return false;
    }
}
