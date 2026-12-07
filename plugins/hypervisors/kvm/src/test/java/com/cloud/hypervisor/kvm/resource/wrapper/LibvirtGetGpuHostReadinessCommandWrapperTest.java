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

import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import com.cloud.agent.api.Answer;
import com.cloud.agent.api.GetGpuHostReadinessAnswer;
import com.cloud.agent.api.GetGpuHostReadinessCommand;
import com.cloud.hypervisor.kvm.resource.LibvirtComputingResource;

@RunWith(MockitoJUnitRunner.class)
public class LibvirtGetGpuHostReadinessCommandWrapperTest {

    @Mock
    private LibvirtComputingResource libvirtComputingResource;

    private Answer execute(Map<String, String> readiness) {
        when(libvirtComputingResource.getGpuHostReadiness()).thenReturn(readiness);
        return new LibvirtGetGpuHostReadinessCommandWrapper()
                .execute(new GetGpuHostReadinessCommand("guid", "host"), libvirtComputingResource);
    }

    @Test
    public void buildsReadinessAnswerFromHostReport() {
        Map<String, String> readiness = new HashMap<>();
        readiness.put("driver_version", "535.104.05");
        readiness.put("iommu_groups", "42");
        readiness.put("vfio_modules", "3");
        readiness.put("sriov_capable_devices", "2");
        readiness.put("fabric_manager", "active");

        GetGpuHostReadinessAnswer answer = (GetGpuHostReadinessAnswer) execute(readiness);

        Assert.assertEquals("535.104.05", answer.getNvidiaDriverVersion());
        Assert.assertTrue(answer.isIommuEnabled());
        Assert.assertTrue(answer.isVfioLoaded());
        Assert.assertEquals(2, answer.getSriovCapableDevices());
        Assert.assertTrue(answer.isFabricManagerActive());
    }

    @Test
    public void handlesUnavailableTooling() {
        Map<String, String> readiness = new HashMap<>();
        readiness.put("driver_version", "");
        readiness.put("iommu_groups", "0");
        readiness.put("vfio_modules", "0");
        readiness.put("sriov_capable_devices", "0");
        readiness.put("fabric_manager", "inactive");

        GetGpuHostReadinessAnswer answer = (GetGpuHostReadinessAnswer) execute(readiness);

        Assert.assertNull(answer.getNvidiaDriverVersion());
        Assert.assertFalse(answer.isIommuEnabled());
        Assert.assertFalse(answer.isVfioLoaded());
        Assert.assertEquals(0, answer.getSriovCapableDevices());
        Assert.assertFalse(answer.isFabricManagerActive());
    }
}
