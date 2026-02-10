package com.cloudsim.scheduling.main;

import com.cloudsim.scheduling.db.TaskDao;
import com.cloudsim.scheduling.model.TaskRecord;
import com.cloudsim.scheduling.simulation.*;

import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;

import java.util.*;

public class MainGA {

    public static void main(String[] args) {

        try {
            System.out.println("Initialising... BASIC GA Scheduling");

            CloudSim.init(1, Calendar.getInstance(), false);
            DatacenterUtil.createDatacenter("Datacenter_0");

            DatacenterBroker broker = new DatacenterBroker("Broker");
            int brokerId = broker.getId();

            // Load tasks from MySQL
            List<TaskRecord> tasks = new TaskDao().fetchTasks();
            int totalTasksLoaded = tasks.size();

            // Create VMs for GA (use SpaceShared like FCFS)
            List<Vm> vms = VmUtil.createVMs(brokerId, 10, "FCFS");
            broker.submitVmList(vms);

            // Convert tasks -> cloudlets
            List<Cloudlet> cloudlets = CloudletUtil.createCloudlets(brokerId, tasks);

            // BASIC GA bind (uses metaMap for deadline penalty)
            GASchedulerBasic.bind(cloudlets, vms, CloudletUtil.metaMap);

            broker.submitCloudletList(cloudlets);

            CloudSim.startSimulation();
            CloudSim.stopSimulation();

            List<Cloudlet> result = broker.getCloudletReceivedList();

            printResultsTable("BASIC GA", result);
            printSummary("BASIC GA", totalTasksLoaded, result);
            printCoreMetrics(result, "MEDIUM"); // Basic GA adaptability MEDIUM

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ------------------- RESULTS TABLE -------------------
    private static void printResultsTable(String algo, List<Cloudlet> result) {
        System.out.println("\n========= " + algo + " RESULTS =========");
        System.out.println("ID\tSTATUS\tVM\tSTART\tFINISH\tEXEC");

        for (Cloudlet c : result) {
            if (c.getCloudletStatus() == Cloudlet.SUCCESS) {
                System.out.println(
                        c.getCloudletId() + "\tSUCCESS\t" +
                        c.getVmId() + "\t" +
                        String.format("%.2f", c.getExecStartTime()) + "\t" +
                        String.format("%.2f", c.getFinishTime()) + "\t" +
                        String.format("%.2f", c.getActualCPUTime())
                );
            }
        }
    }

    // ------------------- SUMMARY -------------------
    private static void printSummary(String algo, int totalTasksLoaded, List<Cloudlet> result) {

        int successCount = 0;
        int failedCount = 0;
        Set<Integer> usedVmIds = new HashSet<>();

        for (Cloudlet c : result) {
            usedVmIds.add(c.getVmId());
            if (c.getCloudletStatus() == Cloudlet.SUCCESS) successCount++;
            else failedCount++;
        }

        int notReturned = totalTasksLoaded - result.size();

        System.out.println("\n========== " + algo + " SUMMARY ==========");
        System.out.println("Total tasks loaded from MySQL   : " + totalTasksLoaded);
        System.out.println("Total tasks returned by broker  : " + result.size());
        System.out.println("Executed successfully (SUCCESS) : " + successCount);
        System.out.println("Failed (non-SUCCESS)            : " + failedCount);
        System.out.println("Not returned / not executed     : " + notReturned);
        System.out.println("Unique VMs used                 : " + usedVmIds.size());
        System.out.println("VM IDs used                     : " + usedVmIds);
        System.out.println("Datacenters used                : 1 (Datacenter_0)");
    }

    // ------------------- ADVANCED METRICS -------------------
 // ------------------- METRICS: Waiting, Makespan, Cost, Utilization -------------------
    private static void printCoreMetrics(List<Cloudlet> result, String algoName) {

        if (result == null || result.isEmpty()) {
            System.out.println("\nNo cloudlets returned. Metrics cannot be computed.");
            return;
        }

        int n = result.size();

        double totalWaiting = 0.0;
        double makespan = 0.0;

        // VM busy time for utilization
        Map<Integer, Double> vmBusyTime = new HashMap<>();

        // Total CPU cost
        double totalCpuCost = 0.0;

        for (Cloudlet c : result) {

            if (c.getCloudletStatus() != Cloudlet.SUCCESS) continue;

            double waiting = c.getExecStartTime();   // submit ≈ 0
            double finish  = c.getFinishTime();
            double exec    = c.getActualCPUTime();

            totalWaiting += waiting;
            makespan = Math.max(makespan, finish);

            int vmId = c.getVmId();
            vmBusyTime.put(vmId, vmBusyTime.getOrDefault(vmId, 0.0) + exec);

            // CloudSim sets costPerSec in cloudlet after execution
            totalCpuCost += exec * c.getCostPerSec();
        }

        double avgWaiting = totalWaiting / n;

        // Utilization: avg VM utilization among used VMs
        int usedVms = vmBusyTime.size();
        double totalBusy = 0.0;
        for (double t : vmBusyTime.values()) totalBusy += t;

        double avgVmUtil = (usedVms > 0 && makespan > 0) ? (totalBusy / (usedVms * makespan)) : 0.0;

        System.out.println("\n========== CORE METRICS (" + algoName + ") ==========");
        System.out.printf("Average Waiting Time     : %.2f%n", avgWaiting);
        System.out.printf("Makespan                 : %.2f%n", makespan);
        System.out.printf("Total CPU Execution Cost : %.4f%n", totalCpuCost);
        System.out.printf("Avg VM Utilization       : %.2f %% %n", avgVmUtil * 100);
    }

}
