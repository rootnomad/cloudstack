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

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;

import com.cloud.agent.api.Answer;
import com.cloud.agent.api.GetGpuHostReadinessAnswer;
import com.cloud.agent.api.GetGpuHostReadinessCommand;
import com.cloud.hypervisor.kvm.resource.LibvirtComputingResource;
import com.cloud.resource.CommandWrapper;
import com.cloud.resource.ResourceWrapper;

@ResourceWrapper(handles = GetGpuHostReadinessCommand.class)
public final class LibvirtGetGpuHostReadinessCommandWrapper extends CommandWrapper<GetGpuHostReadinessCommand, Answer,
        LibvirtComputingResource> {

    @Override
    public Answer execute(final GetGpuHostReadinessCommand command, final LibvirtComputingResource libvirtComputingResource) {
        Map<String, String> readiness = libvirtComputingResource.getGpuHostReadiness();
        String driverVersion = StringUtils.trimToNull(readiness.get("driver_version"));
        boolean iommuEnabled = NumberUtils.toInt(StringUtils.trim(readiness.get("iommu_groups"))) > 0;
        boolean vfioLoaded = NumberUtils.toInt(StringUtils.trim(readiness.get("vfio_modules"))) > 0;
        int sriovCapableDevices = NumberUtils.toInt(StringUtils.trim(readiness.get("sriov_capable_devices")));
        boolean fabricManagerActive = "active".equalsIgnoreCase(StringUtils.trim(readiness.get("fabric_manager")));
        return new GetGpuHostReadinessAnswer(command, driverVersion, iommuEnabled, vfioLoaded, sriovCapableDevices,
                fabricManagerActive);
    }
}
