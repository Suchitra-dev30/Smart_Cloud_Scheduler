package com.cloudsim.scheduling.simulation;

import org.cloudbus.cloudsim.Cloudlet;
import org.cloudbus.cloudsim.Vm;

import java.util.List;

public class FCFSScheduler {

    // FCFS: assign cloudlets to VMs in order (task_id order)
    public static void bind(List<Cloudlet> cloudlets, List<Vm> vms) {

        for (int i = 0; i < cloudlets.size(); i++) {
            Cloudlet cl = cloudlets.get(i);
            Vm vm = vms.get(i % vms.size());

            // IMPORTANT FIX: Set VM directly instead of broker.bindCloudletToVm()
            cl.setVmId(vm.getId());
        }
    }
}
