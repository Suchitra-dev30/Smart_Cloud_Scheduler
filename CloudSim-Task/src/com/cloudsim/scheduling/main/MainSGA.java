package com.cloudsim.scheduling.main;

import com.cloudsim.scheduling.db.TaskDao;
import com.cloudsim.scheduling.model.TaskRecord;
import com.cloudsim.scheduling.simulation.*;

import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;

import java.util.*;

public class MainSGA {

    public static void main(String[] args) {

        try {
            System.out.println("Initialising... SMART GENETIC ALGORITHM (SGA)");

            CloudSim.init(1, Calendar.getInstance(), false);
            DatacenterUtil.createDatacenter("Datacenter_0");

            DatacenterBroker broker = new DatacenterBroker("Broker");
            int brokerId = broker.getId();

            // Load tasks from MySQL
            List<TaskRecord> tasks = new TaskDao().fetchTasks();
            int totalTasksLoaded = tasks.size();

            // Use SpaceShared for GA/SGA experiments
            List<Vm> vms = VmUtil.createVMs(brokerId, 10, "FCFS");
            broker.submitVmList(vms);

            // Create cloudlets
            List<Cloudlet> cloudlets = CloudletUtil.createCloudlets(brokerId, tasks);

            // Bind using SGA mapping
            SGAScheduler.bind(cloudlets, vms, CloudletUtil.metaMap);

            broker.submitCloudletList(cloudlets);

            CloudSim.startSimulation();
            CloudSim.stopSimulation();

            List<Cloudlet> result = broker.getCloudletReceivedList();

            // ✅ ADD THIS (like GA)
            printResultsTable("SGA (PROPOSED)", result);

            printSummary("SGA (PROPOSED)", totalTasksLoaded, result);
            printCoreMetrics(result, "SGA (PROPOSED)");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ------------------- RESULTS TABLE (like GA) -------------------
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
            } else {
                // optional: show failed too (remove if you don't want)
                System.out.println(
                        c.getCloudletId() + "\tFAILED\t" +
                        c.getVmId() + "\t" +
                        String.format("%.2f", c.getExecStartTime()) + "\t" +
                        String.format("%.2f", c.getFinishTime()) + "\t" +
                        String.format("%.2f", c.getActualCPUTime())
                );
            }
        }
    }

    // ------------------- SUMMARY -------------------
    private static void printSummary(String algoName, int totalTasksLoaded, List<Cloudlet> result) {

        int success = 0;
        int failed = 0;
        Set<Integer> vmUsed = new HashSet<>();

        for (Cloudlet c : result) {
            vmUsed.add(c.getVmId());
            if (c.getCloudletStatus() == Cloudlet.SUCCESS) success++;
            else failed++;
        }

        System.out.println("\n========== " + algoName + " SUMMARY ==========");
        System.out.println("Total tasks loaded      : " + totalTasksLoaded);
        System.out.println("Tasks returned by broker: " + result.size());
        System.out.println("SUCCESS                 : " + success);
        System.out.println("FAILED                  : " + failed);
        System.out.println("Not returned/not executed: " + (totalTasksLoaded - result.size()));
        System.out.println("Unique VMs used         : " + vmUsed.size());
        System.out.println("VM IDs used             : " + vmUsed);
        System.out.println("Datacenters used        : 1 (Datacenter_0)");
    }

    // ---------------- CORE METRICS ----------------
    private static void printCoreMetrics(List<Cloudlet> result, String algoName) {

        if (result == null || result.isEmpty()) {
            System.out.println("\nNo cloudlets returned. Metrics cannot be computed.");
            return;
        }

        int n = 0;

        double totalWaiting = 0.0;
        double makespan = 0.0;
        double totalCpuCost = 0.0;

        Map<Integer, Double> vmMinStart = new HashMap<>();
        Map<Integer, Double> vmMaxFinish = new HashMap<>();

        for (Cloudlet c : result) {

            if (c.getCloudletStatus() != Cloudlet.SUCCESS) continue;
            n++;

            double start = c.getExecStartTime();
            double finish = c.getFinishTime();
            double exec = c.getActualCPUTime();

            totalWaiting += start;             // submit ~0
            makespan = Math.max(makespan, finish);

            int vmId = c.getVmId();

            vmMinStart.put(vmId, Math.min(vmMinStart.getOrDefault(vmId, Double.MAX_VALUE), start));
            vmMaxFinish.put(vmId, Math.max(vmMaxFinish.getOrDefault(vmId, 0.0), finish));

            totalCpuCost += exec * c.getCostPerSec();
        }

        if (n == 0) {
            System.out.println("\nNo SUCCESS cloudlets found. Metrics cannot be computed.");
            return;
        }

        double avgWaiting = totalWaiting / n;

        // Avg VM utilization among used VMs
        double utilSum = 0.0;
        int usedVms = vmMaxFinish.size();

        for (int vmId : vmMaxFinish.keySet()) {
            double busy = vmMaxFinish.get(vmId) - vmMinStart.get(vmId);
            double util = (makespan > 0) ? (busy / makespan) : 0.0; // 0..1
            utilSum += util;
        }

        double avgVmUtil = (usedVms > 0) ? (utilSum / usedVms) : 0.0;

        System.out.println("\n========== CORE METRICS (" + algoName + ") ==========");
        System.out.printf("Average Waiting Time     : %.2f%n", avgWaiting);
        System.out.printf("Makespan                 : %.2f%n", makespan);
        System.out.printf("Total CPU Execution Cost : %.4f%n", totalCpuCost);
        System.out.printf("Avg VM Utilization       : %.2f %% %n", avgVmUtil * 100);
    }
}
