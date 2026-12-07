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

import java.util.List;

import org.apache.cloudstack.acl.RoleType;
import org.apache.cloudstack.api.APICommand;
import org.apache.cloudstack.api.ApiCommandResourceType;
import org.apache.cloudstack.api.ApiConstants;
import org.apache.cloudstack.api.BaseAsyncCmd;
import org.apache.cloudstack.api.Parameter;
import org.apache.cloudstack.api.response.HostResponse;
import org.apache.cloudstack.api.response.SuccessResponse;

import com.cloud.event.EventTypes;
import com.cloud.user.Account;

@APICommand(name = "configureGpuMig", description = "Configures Multi-Instance GPU (MIG) on a GPU of a host",
            responseObject = SuccessResponse.class, requestHasSensitiveInfo = false, responseHasSensitiveInfo = false,
            since = "24.0.0", authorized = {RoleType.Admin})
public class ConfigureGpuMigCmd extends BaseAsyncCmd {

    @Parameter(name = ApiConstants.HOST_ID, type = CommandType.UUID, entityType = HostResponse.class, required = true,
               description = "the host that has the GPU")
    private Long hostId;

    @Parameter(name = ApiConstants.BUS_ADDRESS, type = CommandType.STRING, required = true,
               description = "PCI bus address of the GPU, e.g. 0000:01:00.0")
    private String busAddress;

    @Parameter(name = ApiConstants.GPU_MIG_ENABLED, type = CommandType.BOOLEAN, required = true,
               description = "enable (true) or disable (false) MIG mode on the GPU")
    private Boolean migEnabled;

    @Parameter(name = ApiConstants.GPU_MIG_PROFILES, type = CommandType.LIST, collectionType = CommandType.STRING,
               description = "MIG GPU instance profiles to create when enabling, e.g. 1g.10gb")
    private List<String> profiles;

    public Long getHostId() {
        return hostId;
    }

    public String getBusAddress() {
        return busAddress;
    }

    public boolean isMigEnabled() {
        return Boolean.TRUE.equals(migEnabled);
    }

    public List<String> getProfiles() {
        return profiles;
    }

    @Override
    public void execute() {
        String details = gpuService.configureGpuMig(this);
        SuccessResponse response = new SuccessResponse(getCommandName());
        response.setDisplayText(details);
        setResponseObject(response);
    }

    @Override
    public long getEntityOwnerId() {
        return Account.ACCOUNT_ID_SYSTEM;
    }

    @Override
    public String getEventType() {
        return EventTypes.EVENT_GPU_MIG_CONFIGURE;
    }

    @Override
    public String getEventDescription() {
        return String.format("Configuring MIG on host %s", getHostId());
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
