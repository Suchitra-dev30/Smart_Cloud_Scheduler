package com.cloudsim.scheduling.simulation;

import org.cloudbus.cloudsim.*;
import java.util.*;

public class VmUtil {

    // schedulerType = "FCFS" or "RR"
    public static List<Vm> createVMs(int brokerId, int count, String schedulerType) {

        List<Vm> vms = new ArrayList<>();

        long size = 10000;
        long bw = 1000;
        String vmm = "Xen";
        int pesNumber = 4;

        for (int i = 0; i < count; i++) {

            int mips = 500 + (i * 200);
            int ram = 1024;

            CloudletScheduler cloudletScheduler;

            if (schedulerType.equalsIgnoreCase("RR")) {
                cloudletScheduler = new CloudletSchedulerTimeShared(); // RR
            } else {
                cloudletScheduler = new CloudletSchedulerSpaceShared(); // FCFS
            }

            Vm vm = new Vm(
                    i,
                    brokerId,
                    mips,
                    pesNumber,
                    ram,
                    bw,
                    size,
                    vmm,
                    cloudletScheduler
            );

            vms.add(vm);
        }

        return vms;
    }
}
