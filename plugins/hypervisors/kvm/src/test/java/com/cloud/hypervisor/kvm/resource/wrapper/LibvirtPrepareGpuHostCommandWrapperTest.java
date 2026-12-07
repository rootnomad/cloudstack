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
import com.cloud.agent.api.PrepareGpuHostAnswer;
import com.cloud.agent.api.PrepareGpuHostCommand;
import com.cloud.hypervisor.kvm.resource.LibvirtComputingResource;
import com.cloud.utils.exception.CloudRuntimeException;

@RunWith(MockitoJUnitRunner.class)
public class LibvirtPrepareGpuHostCommandWrapperTest {

    @Mock
    private LibvirtComputingResource libvirtComputingResource;

    private Answer execute() {
        return new LibvirtPrepareGpuHostCommandWrapper()
                .execute(new PrepareGpuHostCommand("guid", "host", "/opt/prep.sh"), libvirtComputingResource);
    }

    @Test
    public void reportsDriverVersionsOnSuccess() {
        Map<String, String> result = new HashMap<>();
        result.put("driver_before", "");
        result.put("driver_after", "550.54.15");
        when(libvirtComputingResource.prepareGpuHost("/opt/prep.sh")).thenReturn(result);

        PrepareGpuHostAnswer answer = (PrepareGpuHostAnswer) execute();

        Assert.assertTrue(answer.getResult());
        Assert.assertEquals("", answer.getDriverVersionBefore());
        Assert.assertEquals("550.54.15", answer.getDriverVersionAfter());
    }

    @Test
    public void returnsFailureAnswerWhenPrepThrows() {
        when(libvirtComputingResource.prepareGpuHost("/opt/prep.sh"))
                .thenThrow(new CloudRuntimeException("script failed"));

        PrepareGpuHostAnswer answer = (PrepareGpuHostAnswer) execute();

        Assert.assertFalse(answer.getResult());
        Assert.assertNull(answer.getDriverVersionAfter());
    }
}
