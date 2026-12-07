/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.cloudstack.gpu;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;

import org.apache.cloudstack.api.command.admin.gpu.ConfigureGpuMigCmd;
import org.apache.cloudstack.api.command.admin.gpu.ConfigureSriovVfsCmd;
import org.apache.cloudstack.api.command.admin.gpu.GetGpuHostReadinessCmd;
import org.apache.cloudstack.api.command.admin.gpu.PrepareGpuHostCmd;
import org.apache.cloudstack.api.response.GpuHostReadinessResponse;
import org.apache.cloudstack.api.response.PrepareGpuHostResponse;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import com.cloud.agent.AgentManager;
import com.cloud.agent.api.Answer;
import com.cloud.agent.api.ConfigureGpuMigCommand;
import com.cloud.agent.api.ConfigureSriovVfsCommand;
import com.cloud.agent.api.GetGpuHostReadinessAnswer;
import com.cloud.agent.api.GetGpuHostReadinessCommand;
import com.cloud.agent.api.PrepareGpuHostAnswer;
import com.cloud.agent.api.PrepareGpuHostCommand;
import com.cloud.agent.api.VgpuTypesInfo;
import com.cloud.exception.AgentUnavailableException;
import com.cloud.exception.InvalidParameterValueException;
import com.cloud.gpu.GpuDeviceVO;
import com.cloud.gpu.dao.GpuDeviceDao;
import com.cloud.host.HostVO;
import com.cloud.host.Status;
import com.cloud.host.dao.HostDao;
import com.cloud.hypervisor.Hypervisor;
import com.cloud.resource.ResourceManager;
import com.cloud.utils.exception.CloudRuntimeException;

@RunWith(MockitoJUnitRunner.class)
public class GpuServiceHostPrepTest {

    private static final long HOST_ID = 1L;
    private static final String BUS = "0000:01:00.0";
    private static final String PREP_SCRIPT = "/opt/gpu-prep.sh";

    @Mock
    private HostDao hostDao;

    @Mock
    private AgentManager agentManager;

    @Mock
    private GpuDeviceDao gpuDeviceDao;

    @Mock
    private ResourceManager resourceManager;

    @InjectMocks
    private GpuServiceImpl gpuService = new GpuServiceImpl();

    private HostVO host(Hypervisor.HypervisorType hypervisorType, Status status) {
        HostVO host = mock(HostVO.class);
        lenient().when(host.getId()).thenReturn(HOST_ID);
        lenient().when(host.getUuid()).thenReturn("host-uuid");
        lenient().when(host.getHypervisorType()).thenReturn(hypervisorType);
        lenient().when(host.getStatus()).thenReturn(status);
        when(hostDao.findById(HOST_ID)).thenReturn(host);
        return host;
    }

    private HostVO kvmHostUp() {
        return host(Hypervisor.HypervisorType.KVM, Status.Up);
    }

    private GpuDeviceVO deviceAssignedTo(Long vmId) {
        GpuDeviceVO device = new GpuDeviceVO();
        device.setBusAddress(BUS);
        device.setVmId(vmId);
        return device;
    }

    private ConfigureGpuMigCmd migCmd(boolean enable, String... profiles) {
        ConfigureGpuMigCmd cmd = mock(ConfigureGpuMigCmd.class);
        when(cmd.getHostId()).thenReturn(HOST_ID);
        when(cmd.getBusAddress()).thenReturn(BUS);
        lenient().when(cmd.isMigEnabled()).thenReturn(enable);
        lenient().when(cmd.getProfiles()).thenReturn(Arrays.asList(profiles));
        return cmd;
    }

    private ConfigureSriovVfsCmd sriovCmd(int numVfs) {
        ConfigureSriovVfsCmd cmd = mock(ConfigureSriovVfsCmd.class);
        when(cmd.getHostId()).thenReturn(HOST_ID);
        when(cmd.getBusAddress()).thenReturn(BUS);
        lenient().when(cmd.getNumVfs()).thenReturn(numVfs);
        return cmd;
    }

    private GetGpuHostReadinessCmd readinessCmd() {
        GetGpuHostReadinessCmd cmd = mock(GetGpuHostReadinessCmd.class);
        when(cmd.getHostId()).thenReturn(HOST_ID);
        return cmd;
    }

    @Test
    public void getGpuHostReadinessReturnsTheAgentReport() throws Exception {
        kvmHostUp();
        when(agentManager.send(eq(HOST_ID), any(GetGpuHostReadinessCommand.class))).thenReturn(
                new GetGpuHostReadinessAnswer(new GetGpuHostReadinessCommand("guid", "host"), "550.54", true, true, 4, true));

        GpuHostReadinessResponse response = gpuService.getGpuHostReadiness(readinessCmd());

        Assert.assertEquals("550.54", response.getNvidiaDriverVersion());
        Assert.assertEquals(Integer.valueOf(4), response.getSriovCapableDevices());
        Assert.assertTrue(response.getFabricManagerActive());
    }

    @Test(expected = InvalidParameterValueException.class)
    public void getGpuHostReadinessRejectsAnUnknownHost() {
        gpuService.getGpuHostReadiness(readinessCmd());
    }

    @Test(expected = InvalidParameterValueException.class)
    public void getGpuHostReadinessRejectsANonKvmHost() {
        host(Hypervisor.HypervisorType.VMware, Status.Up);

        gpuService.getGpuHostReadiness(readinessCmd());
    }

    @Test(expected = InvalidParameterValueException.class)
    public void getGpuHostReadinessRejectsAHostThatIsNotUp() throws Exception {
        host(Hypervisor.HypervisorType.KVM, Status.Disconnected);

        try {
            gpuService.getGpuHostReadiness(readinessCmd());
        } finally {
            verify(agentManager, never()).send(anyLong(), any(GetGpuHostReadinessCommand.class));
        }
    }

    @Test(expected = CloudRuntimeException.class)
    public void getGpuHostReadinessFailsWhenTheAgentIsUnreachable() throws Exception {
        kvmHostUp();
        when(agentManager.send(eq(HOST_ID), any(GetGpuHostReadinessCommand.class)))
                .thenThrow(new AgentUnavailableException("agent down", HOST_ID));

        gpuService.getGpuHostReadiness(readinessCmd());
    }

    @Test
    public void configureGpuMigReturnsTheLayoutAndRefreshesTheDevices() throws Exception {
        HostVO host = kvmHostUp();
        HashMap<String, HashMap<String, VgpuTypesInfo>> stats = new HashMap<>();
        stats.put("group", new HashMap<>());
        when(resourceManager.getGPUStatistics(host)).thenReturn(stats);
        when(agentManager.send(eq(HOST_ID), any(ConfigureGpuMigCommand.class)))
                .thenReturn(new Answer(new ConfigureGpuMigCommand(BUS, true, null), true, "GPU 0 1g.10gb"));

        Assert.assertEquals("GPU 0 1g.10gb", gpuService.configureGpuMig(migCmd(true, "1g.10gb")));
        verify(resourceManager).updateGPUDetails(HOST_ID, stats);
    }

    @Test
    public void configureGpuMigDisablesWithoutRequiringALayout() throws Exception {
        HostVO host = kvmHostUp();
        when(agentManager.send(eq(HOST_ID), any(ConfigureGpuMigCommand.class)))
                .thenReturn(new Answer(new ConfigureGpuMigCommand(BUS, false, null), true, ""));

        Assert.assertEquals("", gpuService.configureGpuMig(migCmd(false)));
        verify(resourceManager).getGPUStatistics(host);
    }

    @Test(expected = CloudRuntimeException.class)
    public void configureGpuMigFailsWhenTheHostCreatesNoInstances() throws Exception {
        HostVO host = kvmHostUp();
        when(agentManager.send(eq(HOST_ID), any(ConfigureGpuMigCommand.class)))
                .thenReturn(new Answer(new ConfigureGpuMigCommand(BUS, true, null), true, ""));

        try {
            gpuService.configureGpuMig(migCmd(true, "1g.10gb"));
        } finally {
            verify(resourceManager, never()).getGPUStatistics(host);
        }
    }

    @Test(expected = CloudRuntimeException.class)
    public void configureGpuMigIsRefusedWhenTheGpuIsAssignedToAVm() throws Exception {
        kvmHostUp();
        when(gpuDeviceDao.findByHostIdAndBusAddress(HOST_ID, BUS)).thenReturn(deviceAssignedTo(5L));

        try {
            gpuService.configureGpuMig(migCmd(true, "1g.10gb"));
        } finally {
            verify(agentManager, never()).send(anyLong(), any(ConfigureGpuMigCommand.class));
        }
    }

    @Test(expected = CloudRuntimeException.class)
    public void configureGpuMigIsRefusedWhenAPartitionIsAssignedToAVm() throws Exception {
        kvmHostUp();
        GpuDeviceVO physical = deviceAssignedTo(null);
        when(gpuDeviceDao.findByHostIdAndBusAddress(HOST_ID, BUS)).thenReturn(physical);
        when(gpuDeviceDao.listByParentGpuDeviceId(physical.getId()))
                .thenReturn(Collections.singletonList(deviceAssignedTo(7L)));

        try {
            gpuService.configureGpuMig(migCmd(true, "1g.10gb"));
        } finally {
            verify(agentManager, never()).send(anyLong(), any(ConfigureGpuMigCommand.class));
        }
    }

    @Test
    public void configureGpuMigProceedsWhenTheGpuAndItsPartitionsAreFree() throws Exception {
        kvmHostUp();
        GpuDeviceVO physical = deviceAssignedTo(null);
        when(gpuDeviceDao.findByHostIdAndBusAddress(HOST_ID, BUS)).thenReturn(physical);
        when(gpuDeviceDao.listByParentGpuDeviceId(physical.getId()))
                .thenReturn(Collections.singletonList(deviceAssignedTo(null)));
        when(agentManager.send(eq(HOST_ID), any(ConfigureGpuMigCommand.class)))
                .thenReturn(new Answer(new ConfigureGpuMigCommand(BUS, true, null), true, "GPU 0 3g.20gb"));

        Assert.assertEquals("GPU 0 3g.20gb", gpuService.configureGpuMig(migCmd(true, "3g.20gb")));
    }

    @Test
    public void configureSriovVfsReturnsTheVfCountAndRefreshesTheDevices() throws Exception {
        HostVO host = kvmHostUp();
        when(agentManager.send(eq(HOST_ID), any(ConfigureSriovVfsCommand.class)))
                .thenReturn(new Answer(new ConfigureSriovVfsCommand(BUS, 4), true, "4"));

        Assert.assertEquals("4", gpuService.configureSriovVfs(sriovCmd(4)));
        verify(resourceManager).getGPUStatistics(host);
    }

    @Test(expected = CloudRuntimeException.class)
    public void configureSriovVfsFailsWhenTheAgentReportsAFailure() throws Exception {
        HostVO host = kvmHostUp();
        when(agentManager.send(eq(HOST_ID), any(ConfigureSriovVfsCommand.class)))
                .thenReturn(new Answer(new ConfigureSriovVfsCommand(BUS, 4), false, "write error"));

        try {
            gpuService.configureSriovVfs(sriovCmd(4));
        } finally {
            verify(resourceManager, never()).getGPUStatistics(host);
        }
    }

    @Test(expected = CloudRuntimeException.class)
    public void configureSriovVfsIsRefusedWhenTheGpuIsAssignedToAVm() throws Exception {
        kvmHostUp();
        when(gpuDeviceDao.findByHostIdAndBusAddress(HOST_ID, BUS)).thenReturn(deviceAssignedTo(9L));

        try {
            gpuService.configureSriovVfs(sriovCmd(4));
        } finally {
            verify(agentManager, never()).send(anyLong(), any(ConfigureSriovVfsCommand.class));
        }
    }

    @Test(expected = InvalidParameterValueException.class)
    public void prepareGpuHostIsRefusedWithoutAPrepScript() throws Exception {
        try {
            gpuService.prepareGpuHostInternal(mock(HostVO.class), "");
        } finally {
            verify(agentManager, never()).send(anyLong(), any(PrepareGpuHostCommand.class));
        }
    }

    @Test(expected = InvalidParameterValueException.class)
    public void prepareGpuHostIsRefusedWithANullPrepScript() {
        gpuService.prepareGpuHostInternal(mock(HostVO.class), null);
    }

    @Test(expected = InvalidParameterValueException.class)
    public void prepareGpuHostIsRefusedWhileAGpuOnTheHostIsAssignedToAVm() throws Exception {
        HostVO host = mock(HostVO.class);
        when(host.getId()).thenReturn(HOST_ID);
        when(gpuDeviceDao.listByHostId(HOST_ID)).thenReturn(Arrays.asList(deviceAssignedTo(null), deviceAssignedTo(3L)));

        try {
            gpuService.prepareGpuHostInternal(host, PREP_SCRIPT);
        } finally {
            verify(agentManager, never()).send(anyLong(), any(PrepareGpuHostCommand.class));
        }
    }

    @Test
    public void prepareGpuHostRunsTheScriptReportsTheDriverVersionsAndRefreshesTheDevices() throws Exception {
        HostVO host = mock(HostVO.class);
        when(host.getId()).thenReturn(HOST_ID);
        when(host.getUuid()).thenReturn("host-uuid");
        when(gpuDeviceDao.listByHostId(HOST_ID)).thenReturn(Collections.singletonList(deviceAssignedTo(null)));
        when(agentManager.send(eq(HOST_ID), any(PrepareGpuHostCommand.class))).thenReturn(
                new PrepareGpuHostAnswer(new PrepareGpuHostCommand("guid", "host", PREP_SCRIPT), true, "ok", "535.104", "550.54"));

        PrepareGpuHostResponse response = gpuService.prepareGpuHostInternal(host, PREP_SCRIPT);

        Assert.assertTrue(response.getSuccess());
        Assert.assertEquals("535.104", response.getDriverVersionBefore());
        Assert.assertEquals("550.54", response.getDriverVersionAfter());
        verify(resourceManager).getGPUStatistics(host);
    }

    @Test
    public void prepareGpuHostCommandWaitsLongerThanTheAgentScriptTimeout() {
        PrepareGpuHostCommand command = new PrepareGpuHostCommand("guid", "host", PREP_SCRIPT);

        Assert.assertEquals(PrepareGpuHostCommand.PREP_WAIT_SECONDS, command.getWait());
        Assert.assertTrue(command.getWait() > 30 * 60);
    }

    @Test
    public void getConfigKeysRegistersTheHostPrepScriptSetting() {
        Assert.assertTrue(Arrays.asList(gpuService.getConfigKeys()).contains(GpuServiceImpl.GpuHostPrepScript));
    }

    @Test
    public void configureGpuMigEnablesWithoutProfilesEvenWithAnEmptyLayout() throws Exception {
        kvmHostUp();
        when(agentManager.send(eq(HOST_ID), any(ConfigureGpuMigCommand.class)))
                .thenReturn(new Answer(new ConfigureGpuMigCommand(BUS, true, null), true, ""));

        Assert.assertEquals("", gpuService.configureGpuMig(migCmd(true)));
    }

    @Test(expected = InvalidParameterValueException.class)
    public void prepareGpuHostIsRefusedWhenTheSettingIsNotConfigured() throws Exception {
        HostVO host = kvmHostUp();
        when(host.getClusterId()).thenReturn(null);
        PrepareGpuHostCmd cmd = mock(PrepareGpuHostCmd.class);
        when(cmd.getHostId()).thenReturn(HOST_ID);

        try {
            gpuService.prepareGpuHost(cmd);
        } finally {
            verify(agentManager, never()).send(anyLong(), any(PrepareGpuHostCommand.class));
        }
    }

    @Test(expected = CloudRuntimeException.class)
    public void prepareGpuHostFailsOnAnUnexpectedAnswer() throws Exception {
        HostVO host = mock(HostVO.class);
        when(host.getId()).thenReturn(HOST_ID);
        when(gpuDeviceDao.listByHostId(HOST_ID)).thenReturn(Collections.emptyList());
        when(agentManager.send(eq(HOST_ID), any(PrepareGpuHostCommand.class)))
                .thenReturn(new Answer(new PrepareGpuHostCommand("guid", "host", PREP_SCRIPT), true, "ok"));

        gpuService.prepareGpuHostInternal(host, PREP_SCRIPT);
    }

    @Test(expected = CloudRuntimeException.class)
    public void getGpuHostReadinessFailsOnAnUnexpectedAnswer() throws Exception {
        kvmHostUp();
        when(agentManager.send(eq(HOST_ID), any(GetGpuHostReadinessCommand.class)))
                .thenReturn(new Answer(new GetGpuHostReadinessCommand("guid", "host"), true, "ok"));

        gpuService.getGpuHostReadiness(readinessCmd());
    }

    @Test
    public void getGpuHostReadinessReportsWhenTheAgentGivesNoAnswer() throws Exception {
        kvmHostUp();
        when(agentManager.send(eq(HOST_ID), any(GetGpuHostReadinessCommand.class))).thenReturn(null);

        try {
            gpuService.getGpuHostReadiness(readinessCmd());
            Assert.fail("expected a failure");
        } catch (CloudRuntimeException e) {
            Assert.assertTrue(e.getMessage().contains("no answer from agent"));
        }
    }

    @Test(expected = CloudRuntimeException.class)
    public void configureSriovVfsFindsADeviceStoredWithoutTheDomainWhenGivenTheFullAddress() throws Exception {
        kvmHostUp();
        when(gpuDeviceDao.findByHostIdAndBusAddress(HOST_ID, "01:00.0")).thenReturn(deviceAssignedTo(11L));

        try {
            gpuService.configureSriovVfs(sriovCmd(4));
        } finally {
            verify(agentManager, never()).send(anyLong(), any(ConfigureSriovVfsCommand.class));
        }
    }

    @Test
    public void findGpuDeviceByBusAddressFindsADeviceStoredWithTheDomainWhenGivenTheShortAddress() {
        HostVO host = mock(HostVO.class);
        when(host.getId()).thenReturn(HOST_ID);
        GpuDeviceVO device = deviceAssignedTo(null);
        when(gpuDeviceDao.findByHostIdAndBusAddress(HOST_ID, "0000:01:00.0")).thenReturn(device);

        Assert.assertSame(device, gpuService.findGpuDeviceByBusAddress(host, "01:00.0"));
    }

    @Test
    public void configureGpuMigRejectsAnInvalidBusAddressWithoutContactingTheHost() throws Exception {
        kvmHostUp();
        ConfigureGpuMigCmd cmd = mock(ConfigureGpuMigCmd.class);
        when(cmd.getHostId()).thenReturn(HOST_ID);
        when(cmd.getBusAddress()).thenReturn("17:00.0;reboot");

        try {
            gpuService.configureGpuMig(cmd);
            Assert.fail("expected a failure");
        } catch (InvalidParameterValueException e) {
            Assert.assertTrue(e.getMessage().startsWith("Invalid GPU PCI bus address"));
        }
        verify(agentManager, never()).send(anyLong(), any(ConfigureGpuMigCommand.class));
    }

    @Test(expected = InvalidParameterValueException.class)
    public void configureSriovVfsReportsAGpuInUseAsAnInvalidParameter() throws Exception {
        kvmHostUp();
        when(gpuDeviceDao.findByHostIdAndBusAddress(HOST_ID, BUS)).thenReturn(deviceAssignedTo(9L));

        gpuService.configureSriovVfs(sriovCmd(4));
    }
}
