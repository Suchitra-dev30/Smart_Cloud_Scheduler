package com.cloudsim.scheduling.simulation;

import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.provisioners.*;
import java.util.*;

public class DatacenterUtil {

    public static Datacenter createDatacenter(String name) throws Exception {

        List<Host> hostList = new ArrayList<>();

        List<Pe> peList = new ArrayList<>();
        int mips = 10000;

        for (int i = 0; i < 40; i++) {
            peList.add(new Pe(i, new PeProvisionerSimple(mips)));
        }

        Host host = new Host(
                0,
                new RamProvisionerSimple(16384),
                new BwProvisionerSimple(100000),
                1000000,
                peList,
                new VmSchedulerTimeShared(peList)
        );

        hostList.add(host);

        DatacenterCharacteristics ch = new DatacenterCharacteristics(
                "x86", "Linux", "Xen",
                hostList, 10.0,
                3.0, 0.05, 0.1, 0.1
        );

        return new Datacenter(
                name,
                ch,
                new VmAllocationPolicySimple(hostList),
                new LinkedList<>(),
                0
        );
    }
}
