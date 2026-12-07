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
package com.cloud.hypervisor.kvm.resource;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.io.BufferedReader;
import java.io.StringReader;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InOrder;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;

import com.cloud.utils.exception.CloudRuntimeException;
import com.cloud.utils.script.OutputInterpreter;
import com.cloud.utils.script.Script;

@RunWith(MockitoJUnitRunner.class)
public class LibvirtComputingResourceGpuHostTest {

    private static final String BUS = "0000:01:00.0";

    private LibvirtComputingResource resource;

    @Before
    public void setUp() {
        resource = spy(new LibvirtComputingResource());
    }

    @Test
    public void validateGpuBusAddressAcceptsAPciAddress() {
        Assert.assertEquals(BUS, resource.validateGpuBusAddress(BUS));
    }

    @Test
    public void validateGpuBusAddressRejectsShellAndPathInput() {
        for (String bad : Arrays.asList(null, "", "0000:01:00.0; reboot", "0000:01:00.0 -mig 0", "../../etc", "$(id)", "17:00", "zz:00.0", "0000:01:00.0.1")) {
            try {
                resource.validateGpuBusAddress(bad);
                Assert.fail("accepted " + bad);
            } catch (CloudRuntimeException expected) {
                Assert.assertTrue(expected.getMessage().startsWith("Invalid GPU PCI bus address"));
            }
        }
    }

    @Test
    public void validateMigProfilesJoinsValidProfiles() {
        Assert.assertEquals("1g.10gb,3g.20gb,1g.10gb+me", resource.validateMigProfiles(Arrays.asList("1g.10gb", "3g.20gb", "1g.10gb+me")));
    }

    @Test
    public void validateMigProfilesRejectsShellInput() {
        for (String bad : Arrays.asList(null, "1g.10gb;reboot", "1g.10gb -C", "`id`")) {
            try {
                resource.validateMigProfiles(Collections.singletonList(bad));
                Assert.fail("accepted " + bad);
            } catch (CloudRuntimeException expected) {
                Assert.assertTrue(expected.getMessage().startsWith("Invalid MIG profile"));
            }
        }
    }

    @Test
    public void configureGpuMigEnablesMigCreatesTheInstancesAndReturnsTheLayout() {
        doReturn("Disabled\n").when(resource).runGpuHostCommand("nvidia-smi -i " + BUS + " --query-gpu=mig.mode.current --format=csv,noheader 2>/dev/null");
        doReturn("").when(resource).runGpuHostCommandChecked(anyString());
        doReturn("GPU 0 MIG 1g.10gb").when(resource).runGpuHostCommand("nvidia-smi mig -i " + BUS + " -lgi");

        Assert.assertEquals("GPU 0 MIG 1g.10gb", resource.configureGpuMig(BUS, true, Arrays.asList("1g.10gb", "1g.10gb")));

        InOrder order = inOrder(resource);
        order.verify(resource).runGpuHostCommandChecked("nvidia-smi -i " + BUS + " -mig 1");
        order.verify(resource).runGpuHostCommandChecked("nvidia-smi mig -i " + BUS + " -cgi 1g.10gb,1g.10gb -C");
    }

    @Test
    public void configureGpuMigOnlyEnablesMigWhenNoProfilesAreGiven() {
        doReturn("").when(resource).runGpuHostCommandChecked(anyString());
        doReturn("").when(resource).runGpuHostCommand(anyString());
        doReturn("Disabled").when(resource).runGpuHostCommand("nvidia-smi -i " + BUS + " --query-gpu=mig.mode.current --format=csv,noheader 2>/dev/null");

        resource.configureGpuMig(BUS, true, Collections.emptyList());

        verify(resource, times(1)).runGpuHostCommandChecked(anyString());
        verify(resource).runGpuHostCommandChecked("nvidia-smi -i " + BUS + " -mig 1");
    }

    @Test
    public void configureGpuMigTurnsMigBackOffWhenCreatingTheInstancesFails() {
        doReturn("").when(resource).runGpuHostCommandChecked("nvidia-smi -i " + BUS + " -mig 1");
        doThrow(new CloudRuntimeException("insufficient resources")).when(resource)
                .runGpuHostCommandChecked("nvidia-smi mig -i " + BUS + " -cgi 7g.40gb -C");
        doReturn("").when(resource).runGpuHostCommand(anyString());
        doReturn("Disabled").when(resource).runGpuHostCommand("nvidia-smi -i " + BUS + " --query-gpu=mig.mode.current --format=csv,noheader 2>/dev/null");

        try {
            resource.configureGpuMig(BUS, true, Collections.singletonList("7g.40gb"));
            Assert.fail("expected a failure");
        } catch (CloudRuntimeException e) {
            Assert.assertTrue(e.getMessage().contains("MIG mode rolled back: insufficient resources"));
        }
        verify(resource).runGpuHostCommand("nvidia-smi -i " + BUS + " -mig 0");
    }

    @Test
    public void configureGpuMigDestroysTheInstancesBeforeDisablingMig() {
        doReturn("").when(resource).runGpuHostCommand(anyString());
        doReturn("").when(resource).runGpuHostCommandChecked(anyString());

        resource.configureGpuMig(BUS, false, null);

        InOrder order = inOrder(resource);
        order.verify(resource).runGpuHostCommand("nvidia-smi mig -i " + BUS + " -dci");
        order.verify(resource).runGpuHostCommand("nvidia-smi mig -i " + BUS + " -dgi");
        order.verify(resource).runGpuHostCommandChecked("nvidia-smi -i " + BUS + " -mig 0");
    }

    @Test(expected = CloudRuntimeException.class)
    public void configureGpuMigRejectsAnInvalidBusAddressBeforeRunningAnything() {
        try {
            resource.configureGpuMig("0000:01:00.0;reboot", true, null);
        } finally {
            verify(resource, never()).runGpuHostCommandChecked(anyString());
        }
    }

    @Test
    public void configureSriovVfsWritesTheVfCountAndReadsItBack() {
        String path = "/sys/bus/pci/devices/" + BUS + "/sriov_numvfs";
        doReturn("").when(resource).runGpuHostCommandChecked(anyString());
        doReturn("4").when(resource).runGpuHostCommand("cat " + path + " 2>/dev/null");

        Assert.assertEquals("4", resource.configureSriovVfs(BUS, 4));
        verify(resource).runGpuHostCommandChecked("echo 0 > " + path + " 2>/dev/null; echo 4 > " + path);
    }

    @Test(expected = CloudRuntimeException.class)
    public void configureSriovVfsRejectsANegativeCount() {
        try {
            resource.configureSriovVfs(BUS, -1);
        } finally {
            verify(resource, never()).runGpuHostCommandChecked(anyString());
        }
    }

    @Test(expected = CloudRuntimeException.class)
    public void prepareGpuHostRejectsABlankScript() {
        resource.prepareGpuHost(" ");
    }

    @Test
    public void prepareGpuHostRunsTheScriptWithTheLongTimeoutAndReportsTheDriverVersions() {
        doReturn("535.104", "550.54").when(resource).runGpuHostCommand(LibvirtComputingResource.NVIDIA_DRIVER_VERSION_COMMAND);
        doReturn("").when(resource).runGpuHostCommandChecked("/opt/gpu-prep.sh", LibvirtComputingResource.GPU_HOST_PREP_TIMEOUT);

        Map<String, String> result = resource.prepareGpuHost("/opt/gpu-prep.sh");

        Assert.assertEquals("535.104", result.get("driver_before"));
        Assert.assertEquals("550.54", result.get("driver_after"));
    }

    @Test(expected = CloudRuntimeException.class)
    public void prepareGpuHostFailsWhenTheScriptFails() {
        doReturn("535.104").when(resource).runGpuHostCommand(LibvirtComputingResource.NVIDIA_DRIVER_VERSION_COMMAND);
        doThrow(new CloudRuntimeException("exit 1")).when(resource)
                .runGpuHostCommandChecked("/opt/gpu-prep.sh", LibvirtComputingResource.GPU_HOST_PREP_TIMEOUT);

        resource.prepareGpuHost("/opt/gpu-prep.sh");
    }

    @Test
    public void getGpuHostReadinessCollectsEveryCheck() {
        doReturn("x").when(resource).runGpuHostCommand(anyString());

        Map<String, String> readiness = resource.getGpuHostReadiness();

        Assert.assertEquals(5, readiness.size());
        verify(resource).runGpuHostCommand("grep -c '^vfio' /proc/modules 2>/dev/null || true");
        verify(resource).runGpuHostCommand("systemctl is-active nvidia-fabricmanager 2>/dev/null || echo inactive");
        verify(resource).runGpuHostCommand(LibvirtComputingResource.SRIOV_CAPABLE_GPUS_COMMAND);
    }

    private MockedConstruction<Script> scriptReturning(String output, String error) {
        return Mockito.mockConstruction(Script.class, (script, context) ->
                Mockito.when(script.execute(Mockito.any(OutputInterpreter.AllLinesParser.class))).thenAnswer(invocation -> {
                    OutputInterpreter.AllLinesParser parser = invocation.getArgument(0);
                    parser.interpret(new BufferedReader(new StringReader(output)));
                    return error;
                }));
    }

    @Test
    public void runGpuHostCommandReturnsTheOutputEvenWhenTheCommandFails() {
        try (MockedConstruction<Script> scripts = scriptReturning("550.54", "exit 1")) {
            Assert.assertEquals("550.54\n", resource.runGpuHostCommand("nvidia-smi"));
            verify(scripts.constructed().get(0)).add("-c");
            verify(scripts.constructed().get(0)).add("nvidia-smi");
        }
    }

    @Test
    public void runGpuHostCommandCheckedReturnsTheOutputOnSuccess() {
        try (MockedConstruction<Script> ignored = scriptReturning("4", null)) {
            Assert.assertEquals("4\n", resource.runGpuHostCommandChecked("cat sriov_numvfs"));
        }
    }

    @Test
    public void runGpuHostCommandCheckedFailsWhenTheCommandFails() {
        try (MockedConstruction<Script> ignored = scriptReturning("", "exit 6")) {
            resource.runGpuHostCommandChecked("nvidia-smi -i 0000:01:00.0 -mig 1");
            Assert.fail("expected a failure");
        } catch (CloudRuntimeException e) {
            Assert.assertTrue(e.getMessage().contains("exit 6"));
        }
    }

    @Test
    public void validateGpuBusAddressAddsTheDomainToAShortAddress() {
        Assert.assertEquals("0000:17:00.0", resource.validateGpuBusAddress("17:00.0"));
        Assert.assertEquals("0000:af:00.1", resource.validateGpuBusAddress("0000:AF:00.1"));
    }

    @Test
    public void configureGpuMigRefusesAGpuWithoutMigSupport() {
        doReturn("[N/A]\n").when(resource).runGpuHostCommand("nvidia-smi -i " + BUS + " --query-gpu=mig.mode.current --format=csv,noheader 2>/dev/null");

        try {
            resource.configureGpuMig(BUS, true, Collections.singletonList("1g.5gb"));
            Assert.fail("expected a failure");
        } catch (CloudRuntimeException e) {
            Assert.assertTrue(e.getMessage().contains("does not support MIG"));
        }
        verify(resource, never()).runGpuHostCommandChecked(anyString());
    }

    @Test
    public void configureSriovVfsUsesTheFullSysfsAddressForAShortBusAddress() {
        String path = "/sys/bus/pci/devices/0000:17:00.0/sriov_numvfs";
        doReturn("").when(resource).runGpuHostCommandChecked(anyString());
        doReturn("2").when(resource).runGpuHostCommand("cat " + path + " 2>/dev/null");

        Assert.assertEquals("2", resource.configureSriovVfs("17:00.0", 2));
        verify(resource).runGpuHostCommandChecked("echo 0 > " + path + " 2>/dev/null; echo 2 > " + path);
    }

    @Test
    public void parseNvidiaDriverVersionKeepsOnlyAVersion() {
        Assert.assertEquals("580.196.07", LibvirtComputingResource.parseNvidiaDriverVersion("580.196.07\n"));
        Assert.assertNull(LibvirtComputingResource.parseNvidiaDriverVersion(
                "NVIDIA-SMI has failed because it couldn't communicate with the NVIDIA driver.\n"));
        Assert.assertNull(LibvirtComputingResource.parseNvidiaDriverVersion(null));
        Assert.assertNull(LibvirtComputingResource.parseNvidiaDriverVersion(""));
    }

    @Test
    public void prepareGpuHostReportsNoDriverBeforeWhenNvidiaSmiCannotTalkToTheDriver() {
        doReturn("NVIDIA-SMI has failed because it couldn't communicate with the NVIDIA driver.\n", "580.196.07\n")
                .when(resource).runGpuHostCommand(LibvirtComputingResource.NVIDIA_DRIVER_VERSION_COMMAND);
        doReturn("").when(resource).runGpuHostCommandChecked("/opt/gpu-prep.sh", LibvirtComputingResource.GPU_HOST_PREP_TIMEOUT);

        Map<String, String> result = resource.prepareGpuHost("/opt/gpu-prep.sh");

        Assert.assertNull(result.get("driver_before"));
        Assert.assertEquals("580.196.07", result.get("driver_after"));
    }

    @Test
    public void runGpuHostCommandCheckedKeepsOnlyTheTailOfALongFailure() {
        StringBuilder output = new StringBuilder();
        for (int i = 0; i < 400; i++) {
            output.append("apt progress line ").append(i).append('\n');
        }
        output.append("modprobe: ERROR: could not insert 'nvidia': No such device");
        try (MockedConstruction<Script> ignored = scriptReturning("", output.toString())) {
            resource.runGpuHostCommandChecked("/opt/gpu-prep.sh");
            Assert.fail("expected a failure");
        } catch (CloudRuntimeException e) {
            Assert.assertTrue(e.getMessage().endsWith("could not insert 'nvidia': No such device"));
            Assert.assertTrue(e.getMessage().length() < LibvirtComputingResource.GPU_HOST_ERROR_OUTPUT_LIMIT + 200);
            Assert.assertFalse(e.getMessage().contains("apt progress line 0\n"));
        }
    }
}
