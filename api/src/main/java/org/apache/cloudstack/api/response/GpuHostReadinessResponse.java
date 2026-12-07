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

public class GpuHostReadinessResponse extends BaseResponse {

    @SerializedName(ApiConstants.HOST_ID)
    @Param(description = "the host whose GPU readiness is reported")
    private String hostId;

    @SerializedName(ApiConstants.GPU_DRIVER_VERSION)
    @Param(description = "the installed NVIDIA driver version, or null if the driver is not present")
    private String nvidiaDriverVersion;

    @SerializedName(ApiConstants.GPU_IOMMU_ENABLED)
    @Param(description = "whether the IOMMU is enabled on the host")
    private Boolean iommuEnabled;

    @SerializedName(ApiConstants.GPU_VFIO_LOADED)
    @Param(description = "whether the vfio kernel modules are loaded on the host")
    private Boolean vfioLoaded;

    @SerializedName(ApiConstants.GPU_SRIOV_CAPABLE_DEVICES)
    @Param(description = "number of PCI devices on the host that advertise SR-IOV")
    private Integer sriovCapableDevices;

    @SerializedName(ApiConstants.GPU_FABRIC_MANAGER_ACTIVE)
    @Param(description = "whether the NVIDIA fabric manager service is active (required for NVSwitch systems)")
    private Boolean fabricManagerActive;

    public GpuHostReadinessResponse() {
        super("gpuhostreadiness");
    }

    public void setHostId(String hostId) {
        this.hostId = hostId;
    }

    public String getNvidiaDriverVersion() {
        return nvidiaDriverVersion;
    }

    public void setNvidiaDriverVersion(String nvidiaDriverVersion) {
        this.nvidiaDriverVersion = nvidiaDriverVersion;
    }

    public void setIommuEnabled(Boolean iommuEnabled) {
        this.iommuEnabled = iommuEnabled;
    }

    public void setVfioLoaded(Boolean vfioLoaded) {
        this.vfioLoaded = vfioLoaded;
    }

    public Integer getSriovCapableDevices() {
        return sriovCapableDevices;
    }

    public void setSriovCapableDevices(Integer sriovCapableDevices) {
        this.sriovCapableDevices = sriovCapableDevices;
    }

    public Boolean getFabricManagerActive() {
        return fabricManagerActive;
    }

    public void setFabricManagerActive(Boolean fabricManagerActive) {
        this.fabricManagerActive = fabricManagerActive;
    }
}
