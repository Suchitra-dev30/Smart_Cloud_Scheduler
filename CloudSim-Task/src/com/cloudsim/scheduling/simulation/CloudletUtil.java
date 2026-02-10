package com.cloudsim.scheduling.simulation;

import com.cloudsim.scheduling.model.*;
import org.cloudbus.cloudsim.*;
import java.util.*;

public class CloudletUtil {

    public static Map<Integer, TaskMeta> metaMap = new HashMap<>();

    public static List<Cloudlet> createCloudlets(int brokerId, List<TaskRecord> tasks) {

        List<Cloudlet> cloudlets = new ArrayList<>();
        UtilizationModel um = new UtilizationModelFull();

        for (TaskRecord t : tasks) {

            Cloudlet cl = new Cloudlet(
                    t.taskId,
                    t.lengthMi,
                    t.cpu,
                    300,
                    300,
                    um, um, um
            );

            cl.setUserId(brokerId);
            cloudlets.add(cl);

            metaMap.put(t.taskId,
                    new TaskMeta(t.memory, t.deadline, t.priority, t.reliability));
        }
        return cloudlets;
    }
}
