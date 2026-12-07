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

package com.cloud.hypervisor.kvm.resource.wrapper;

import java.util.Map;

import com.cloud.agent.api.Answer;
import com.cloud.agent.api.PrepareGpuHostAnswer;
import com.cloud.agent.api.PrepareGpuHostCommand;
import com.cloud.hypervisor.kvm.resource.LibvirtComputingResource;
import com.cloud.resource.CommandWrapper;
import com.cloud.resource.ResourceWrapper;

@ResourceWrapper(handles = PrepareGpuHostCommand.class)
public final class LibvirtPrepareGpuHostCommandWrapper extends CommandWrapper<PrepareGpuHostCommand, Answer,
        LibvirtComputingResource> {

    @Override
    public Answer execute(final PrepareGpuHostCommand command, final LibvirtComputingResource libvirtComputingResource) {
        try {
            Map<String, String> result = libvirtComputingResource.prepareGpuHost(command.getPrepScript());
            return new PrepareGpuHostAnswer(command, true, "GPU host preparation completed",
                    result.get("driver_before"), result.get("driver_after"));
        } catch (Exception e) {
            return new PrepareGpuHostAnswer(command, false, "GPU host preparation failed: " + e.getMessage(),
                    null, null);
        }
    }
}
