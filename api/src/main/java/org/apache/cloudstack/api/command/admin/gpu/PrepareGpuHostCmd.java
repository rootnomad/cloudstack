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
import org.apache.cloudstack.api.ApiCommandResourceType;
import org.apache.cloudstack.api.ApiConstants;
import org.apache.cloudstack.api.BaseAsyncCmd;
import org.apache.cloudstack.api.Parameter;
import org.apache.cloudstack.api.response.HostResponse;
import org.apache.cloudstack.api.response.PrepareGpuHostResponse;

import com.cloud.event.EventTypes;
import com.cloud.user.Account;

@APICommand(name = "prepareGpuHost",
            description = "Runs the operator-configured GPU host preparation script (for example NVIDIA driver "
                    + "install) on a host and reports the driver version before and after",
            responseObject = PrepareGpuHostResponse.class, requestHasSensitiveInfo = false,
            responseHasSensitiveInfo = false, since = "24.0.0", authorized = {RoleType.Admin})
public class PrepareGpuHostCmd extends BaseAsyncCmd {

    @Parameter(name = ApiConstants.HOST_ID, type = CommandType.UUID, entityType = HostResponse.class, required = true,
               description = "the host to prepare for GPU workloads")
    private Long hostId;

    public Long getHostId() {
        return hostId;
    }

    @Override
    public void execute() {
        PrepareGpuHostResponse response = gpuService.prepareGpuHost(this);
        response.setResponseName(getCommandName());
        setResponseObject(response);
    }

    @Override
    public long getEntityOwnerId() {
        return Account.ACCOUNT_ID_SYSTEM;
    }

    @Override
    public String getEventType() {
        return EventTypes.EVENT_GPU_HOST_PREPARE;
    }

    @Override
    public String getEventDescription() {
        return String.format("Preparing GPU host on host %s", getHostId());
    }

    @Override
    public ApiCommandResourceType getApiResourceType() {
        return ApiCommandResourceType.Host;
    }

    @Override
    public Long getApiResourceId() {
        return getHostId();
    }
}
