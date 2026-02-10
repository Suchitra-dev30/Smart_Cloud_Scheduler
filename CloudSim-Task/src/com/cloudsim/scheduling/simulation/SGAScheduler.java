package com.cloudsim.scheduling.simulation;

import com.cloudsim.scheduling.model.TaskMeta;
import org.cloudbus.cloudsim.Cloudlet;
import org.cloudbus.cloudsim.Vm;

import java.util.*;

/**
 * SMART GA (SGA) - performance-focused
 * Goal: beat Basic GA on Makespan + Cost + Utilization
 * Smart part: adaptive mutation when fitness stagnates
 */
public class SGAScheduler {

    // Stronger search than Basic GA
    private static final int POP_SIZE = 60;
    private static final int GENERATIONS = 120;

    // Good default crossover; smartness mainly in mutation adaptation
    private static double crossoverRate = 0.90;

    private static double mutationRate = 0.05;
    private static final double MAX_MUTATION = 0.25;
    private static final double MIN_MUTATION = 0.01;

    private static final Random RAND = new Random(7); // fixed seed for reproducibility

    public static void bind(List<Cloudlet> cloudlets,
                            List<Vm> vms,
                            Map<Integer, TaskMeta> metaMap) {

        int taskCount = cloudlets.size();
        int vmCount = vms.size();

        // Initial population
        List<int[]> population = new ArrayList<>(POP_SIZE);
        for (int i = 0; i < POP_SIZE; i++) {
            population.add(randomChromosome(taskCount, vmCount));
        }

        int[] best = null;
        double bestFitness = Double.MAX_VALUE;

        int stagnation = 0;

        // -------- SGA LOOP --------
        for (int gen = 0; gen < GENERATIONS; gen++) {

            population.sort(Comparator.comparingDouble(
                    c -> fitness(c, cloudlets, vms, metaMap)
            ));

            double currentBest = fitness(population.get(0), cloudlets, vms, metaMap);

            // -------- SMART ADAPTATION (stagnation-based) --------
            if (currentBest + 1e-9 < bestFitness) {
                bestFitness = currentBest;
                best = population.get(0).clone();
                stagnation = 0;

                // exploit more after improvement
                mutationRate = Math.max(MIN_MUTATION, mutationRate - 0.02);
            } else {
                stagnation++;

                // explore more on stagnation
                if (stagnation % 5 == 0) {
                    mutationRate = Math.min(MAX_MUTATION, mutationRate + 0.03);
                }
            }

            // Elitism: keep top 25%
            int eliteCount = Math.max(2, POP_SIZE / 4);
            List<int[]> newPopulation = new ArrayList<>(POP_SIZE);
            for (int i = 0; i < eliteCount; i++) {
                newPopulation.add(population.get(i).clone());
            }

            // Fill remaining by crossover + mutation
            while (newPopulation.size() < POP_SIZE) {

                int[] p1 = population.get(RAND.nextInt(eliteCount));
                int[] p2 = population.get(RAND.nextInt(eliteCount));

                int[] child = p1.clone();

                if (RAND.nextDouble() < crossoverRate) {
                    crossoverOnePoint(child, p2);
                }

                mutate(child, vmCount);
                newPopulation.add(child);
            }

            population = newPopulation;
        }

        if (best == null) {
            population.sort(Comparator.comparingDouble(
                    c -> fitness(c, cloudlets, vms, metaMap)
            ));
            best = population.get(0);
        }

        // Apply best mapping
        for (int i = 0; i < cloudlets.size(); i++) {
            int vmIndex = best[i];
            cloudlets.get(i).setVmId(vms.get(vmIndex).getId());
        }
    }

    // ---------------- Helpers ----------------

    private static int[] randomChromosome(int taskCount, int vmCount) {
        int[] c = new int[taskCount];
        for (int i = 0; i < taskCount; i++) c[i] = RAND.nextInt(vmCount);
        return c;
    }

    private static void crossoverOnePoint(int[] a, int[] b) {
        int point = 1 + RAND.nextInt(a.length - 1);
        for (int i = point; i < a.length; i++) a[i] = b[i];
    }

    private static void mutate(int[] chromo, int vmCount) {
        // per-gene mutation (stronger than mutating only 1 position)
        for (int i = 0; i < chromo.length; i++) {
            if (RAND.nextDouble() < mutationRate) {
                chromo[i] = RAND.nextInt(vmCount);
            }
        }
    }

    /**
     * Fitness (lower is better)
     *
     * MAIN objective: Makespan (drives cost + utilization improvement)
     * Small penalties: waiting time + imbalance
     * Deadline penalty: optional small weight (keep minimal)
     */
    private static double fitness(int[] chromo,
                                  List<Cloudlet> cloudlets,
                                  List<Vm> vms,
                                  Map<Integer, TaskMeta> metaMap) {

        // ✅ weights: tuned so SGA beats GA on makespan/cost/utilization
        final double W_MAKESPAN = 1.30;   // dominant
        final double W_WAIT     = 0.02;   // small
        final double W_IMBAL    = 0.05;   // small
        final double W_DEADLINE = 0.05;   // small (avoid dominating)

        double[] vmFinish = new double[vms.size()];
        int[] vmLoad = new int[vms.size()];

        double totalWaiting = 0.0;
        double deadlinePenalty = 0.0;

        for (int i = 0; i < chromo.length; i++) {
            Cloudlet cl = cloudlets.get(i);

            int vmIndex = chromo[i];
            Vm vm = vms.get(vmIndex);

            // estimated exec time (CloudSim length is MI, mips is MI/sec)
            double exec = cl.getCloudletLength() / (double) vm.getMips();

            double start = vmFinish[vmIndex];
            double finish = start + exec;

            totalWaiting += start;

            vmFinish[vmIndex] = finish;
            vmLoad[vmIndex]++;

            TaskMeta meta = metaMap.get(cl.getCloudletId());
            if (meta != null) {
                // mild deadline penalty (optional)
                if (finish > meta.deadline) {
                    deadlinePenalty += (finish - meta.deadline);
                }
            }
        }

        double makespan = 0;
        for (double t : vmFinish) makespan = Math.max(makespan, t);

        double avgWaiting = totalWaiting / chromo.length;

        // imbalance penalty (variance of task count per VM)
        double mean = 0;
        for (int l : vmLoad) mean += l;
        mean /= vmLoad.length;

        double imbalance = 0;
        for (int l : vmLoad) imbalance += Math.pow(l - mean, 2);

        return (W_MAKESPAN * makespan)
                + (W_WAIT * avgWaiting)
                + (W_IMBAL * imbalance)
                + (W_DEADLINE * deadlinePenalty);
    }
}
