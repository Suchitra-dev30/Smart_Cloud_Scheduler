package com.cloudsim.scheduling.simulation;

import com.cloudsim.scheduling.model.TaskMeta;
import org.cloudbus.cloudsim.Cloudlet;
import org.cloudbus.cloudsim.Vm;

import java.util.*;

/**
 * BASIC GA (not Smart GA)
 * - fixed crossover and mutation rates
 * - optimizes task->VM mapping using a fitness function
 */
public class GASchedulerBasic {

    private static final int POP_SIZE = 30;
    private static final int GENERATIONS = 50;

    private static final double CROSSOVER_RATE = 0.8; // fixed
    private static final double MUTATION_RATE  = 0.05; // fixed

    private static final Random RAND = new Random();

    public static void bind(List<Cloudlet> cloudlets,
                            List<Vm> vms,
                            Map<Integer, TaskMeta> metaMap) {

        int taskCount = cloudlets.size();
        int vmCount = vms.size();

        // -------- Create initial population (random mappings) --------
        List<int[]> population = new ArrayList<>();
        for (int i = 0; i < POP_SIZE; i++) {
            population.add(randomChromosome(taskCount, vmCount));
        }

        int[] best = null;
        double bestFitness = Double.MAX_VALUE;

        // -------- GA Loop --------
        for (int gen = 0; gen < GENERATIONS; gen++) {

            // Evaluate & keep best
            for (int[] chromo : population) {
                double fit = fitness(chromo, cloudlets, vms, metaMap);
                if (fit < bestFitness) {
                    bestFitness = fit;
                    best = chromo.clone();
                }
            }

            // Selection (tournament)
            List<int[]> newPopulation = new ArrayList<>();
            while (newPopulation.size() < POP_SIZE) {

                int[] parent1 = tournamentSelect(population, cloudlets, vms, metaMap);
                int[] parent2 = tournamentSelect(population, cloudlets, vms, metaMap);

                int[] child1 = parent1.clone();
                int[] child2 = parent2.clone();

                // Crossover
                if (RAND.nextDouble() < CROSSOVER_RATE) {
                    crossoverOnePoint(child1, child2);
                }

                // Mutation
                mutate(child1, vmCount);
                mutate(child2, vmCount);

                newPopulation.add(child1);
                if (newPopulation.size() < POP_SIZE) newPopulation.add(child2);
            }

            population = newPopulation;
        }

        // -------- Apply best mapping to Cloudlets --------
        if (best == null) best = population.get(0);

        for (int i = 0; i < cloudlets.size(); i++) {
            int vmIndex = best[i];
            cloudlets.get(i).setVmId(vms.get(vmIndex).getId());
        }

        // Optional debug
        // System.out.println("BASIC GA Best Fitness: " + bestFitness);
    }

    // ----------------- Helpers -----------------

    private static int[] randomChromosome(int taskCount, int vmCount) {
        int[] c = new int[taskCount];
        for (int i = 0; i < taskCount; i++) c[i] = RAND.nextInt(vmCount);
        return c;
    }

    private static int[] tournamentSelect(List<int[]> population,
                                          List<Cloudlet> cloudlets,
                                          List<Vm> vms,
                                          Map<Integer, TaskMeta> metaMap) {

        int k = 3; // tournament size
        int[] best = null;
        double bestFit = Double.MAX_VALUE;

        for (int i = 0; i < k; i++) {
            int[] cand = population.get(RAND.nextInt(population.size()));
            double fit = fitness(cand, cloudlets, vms, metaMap);
            if (fit < bestFit) {
                bestFit = fit;
                best = cand;
            }
        }
        return best.clone();
    }

    private static void crossoverOnePoint(int[] a, int[] b) {
        int point = 1 + RAND.nextInt(a.length - 1);
        for (int i = point; i < a.length; i++) {
            int temp = a[i];
            a[i] = b[i];
            b[i] = temp;
        }
    }

    private static void mutate(int[] chromo, int vmCount) {
        if (RAND.nextDouble() < MUTATION_RATE) {
            int idx = RAND.nextInt(chromo.length);
            chromo[idx] = RAND.nextInt(vmCount);
        }
    }

    /**
     * Fitness = Makespan + DeadlinePenalty
     *
     * Makespan is estimated by summing execution time per VM:
     * execTime(task) = taskLength / vmMips  (rough approximation)
     */
    private static double fitness(int[] chromo,
                                  List<Cloudlet> cloudlets,
                                  List<Vm> vms,
                                  Map<Integer, TaskMeta> metaMap) {

        double[] vmFinish = new double[vms.size()];

        double deadlinePenalty = 0.0;

        for (int i = 0; i < chromo.length; i++) {

            Cloudlet cl = cloudlets.get(i);
            int vmIndex = chromo[i];
            Vm vm = vms.get(vmIndex);

            // estimated execution time (simple, explainable)
            double exec = cl.getCloudletLength() / (double) vm.getMips();

            // schedule onto VM timeline
            double start = vmFinish[vmIndex];
            double finish = start + exec;
            vmFinish[vmIndex] = finish;

            // deadline penalty (optional but good for GA)
            TaskMeta meta = metaMap.get(cl.getCloudletId());
            if (meta != null) {
                double deadline = meta.deadline;
                if (finish > deadline) {
                    deadlinePenalty += (finish - deadline) * 10; // weight
                }
            }
        }

        double makespan = 0;
        for (double t : vmFinish) makespan = Math.max(makespan, t);

        return makespan + deadlinePenalty;
    }
}
