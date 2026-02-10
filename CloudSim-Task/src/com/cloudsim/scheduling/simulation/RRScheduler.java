package com.cloudsim.scheduling.simulation;

import org.cloudbus.cloudsim.Cloudlet;
import org.cloudbus.cloudsim.Vm;

import java.util.List;

public class RRScheduler {

    // Round Robin assignment of tasks to VMs
    public static void bind(List<Cloudlet> cloudlets, List<Vm> vms) {
        int vmIndex = 0;

        for (Cloudlet cl : cloudlets) {
            cl.setVmId(vms.get(vmIndex).getId());
            vmIndex = (vmIndex + 1) % vms.size();
        }
    }
}
