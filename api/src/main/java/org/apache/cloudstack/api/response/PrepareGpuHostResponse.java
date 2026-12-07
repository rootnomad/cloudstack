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
package org.apache.cloudstack.api.response;

import com.cloud.serializer.Param;
import com.google.gson.annotations.SerializedName;
import org.apache.cloudstack.api.ApiConstants;
import org.apache.cloudstack.api.BaseResponse;

public class PrepareGpuHostResponse extends BaseResponse {

    @SerializedName(ApiConstants.HOST_ID)
    @Param(description = "the host that was prepared")
    private String hostId;

    @SerializedName(ApiConstants.SUCCESS)
    @Param(description = "whether the host preparation completed successfully")
    private Boolean success;

    @SerializedName(ApiConstants.DETAILS)
    @Param(description = "details of the host preparation run")
    private String details;

    @SerializedName(ApiConstants.GPU_DRIVER_VERSION_BEFORE)
    @Param(description = "the NVIDIA driver version observed before preparation")
    private String driverVersionBefore;

    @SerializedName(ApiConstants.GPU_DRIVER_VERSION_AFTER)
    @Param(description = "the NVIDIA driver version observed after preparation")
    private String driverVersionAfter;

    public PrepareGpuHostResponse() {
        super("preparegpuhost");
    }

    public void setHostId(String hostId) {
        this.hostId = hostId;
    }

    public Boolean getSuccess() {
        return success;
    }

    public void setSuccess(Boolean success) {
        this.success = success;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public String getDriverVersionBefore() {
        return driverVersionBefore;
    }

    public void setDriverVersionBefore(String driverVersionBefore) {
        this.driverVersionBefore = driverVersionBefore;
    }

    public String getDriverVersionAfter() {
        return driverVersionAfter;
    }

    public void setDriverVersionAfter(String driverVersionAfter) {
        this.driverVersionAfter = driverVersionAfter;
    }
}
