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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.util.Arrays;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import com.cloud.agent.api.Answer;
import com.cloud.agent.api.ConfigureGpuMigCommand;
import com.cloud.hypervisor.kvm.resource.LibvirtComputingResource;

@RunWith(MockitoJUnitRunner.class)
public class LibvirtConfigureGpuMigCommandWrapperTest {

    @Mock
    private LibvirtComputingResource libvirtComputingResource;

    @Test
    public void returnsMigLayoutOnSuccess() {
        when(libvirtComputingResource.configureGpuMig(anyString(), anyBoolean(), any())).thenReturn("GPU 0 MIG 1g.10gb");
        ConfigureGpuMigCommand command = new ConfigureGpuMigCommand("0000:01:00.0", true, Arrays.asList("1g.10gb"));

        Answer answer = new LibvirtConfigureGpuMigCommandWrapper().execute(command, libvirtComputingResource);

        Assert.assertTrue(answer.getResult());
        Assert.assertEquals("GPU 0 MIG 1g.10gb", answer.getDetails());
    }

    @Test
    public void returnsFailedAnswerOnError() {
        when(libvirtComputingResource.configureGpuMig(anyString(), anyBoolean(), any()))
                .thenThrow(new RuntimeException("nvidia-smi not found"));
        ConfigureGpuMigCommand command = new ConfigureGpuMigCommand("0000:01:00.0", true, Arrays.asList("1g.10gb"));

        Answer answer = new LibvirtConfigureGpuMigCommandWrapper().execute(command, libvirtComputingResource);

        Assert.assertFalse(answer.getResult());
        Assert.assertEquals("nvidia-smi not found", answer.getDetails());
    }
}
