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
package org.apache.cloudstack.api.command.admin.gpu;

import org.apache.cloudstack.acl.RoleType;
import org.apache.cloudstack.api.APICommand;
import org.apache.cloudstack.api.ApiConstants;
import org.apache.cloudstack.api.BaseCmd;
import org.apache.cloudstack.api.Parameter;
import org.apache.cloudstack.api.response.GpuHostReadinessResponse;
import org.apache.cloudstack.api.response.HostResponse;

import com.cloud.user.Account;

@APICommand(name = "getGpuHostReadiness",
            description = "Reports a host's readiness to host GPUs (NVIDIA driver, IOMMU, vfio, SR-IOV, fabric manager)",
            responseObject = GpuHostReadinessResponse.class, requestHasSensitiveInfo = false,
            responseHasSensitiveInfo = false, since = "24.0.0", authorized = {RoleType.Admin})
public class GetGpuHostReadinessCmd extends BaseCmd {

    @Parameter(name = ApiConstants.HOST_ID, type = CommandType.UUID, entityType = HostResponse.class, required = true,
               description = "the host to report GPU readiness for")
    private Long hostId;

    public Long getHostId() {
        return hostId;
    }

    @Override
    public void execute() {
        GpuHostReadinessResponse response = gpuService.getGpuHostReadiness(this);
        response.setResponseName(getCommandName());
        setResponseObject(response);
    }

    @Override
    public long getEntityOwnerId() {
        return Account.ACCOUNT_ID_SYSTEM;
    }
}
