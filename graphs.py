import matplotlib.pyplot as plt

algos = ["FCFS", "RR", "GA", "SGA (PROPOSED)"]

avg_wait = [3.72, 0.10, 4.86, 2.87]
makespan = [33.65, 33.64, 22.25, 17.37]
cpu_cost = [568.7942, 1574.4864, 527.2867, 510.8305]
vm_util  = [36.21, 155.99, 78.99, 63.60]   # percent values

def bar_chart(title, y_label, values):
    plt.figure()
    plt.bar(algos, values)
    plt.title(title)
    plt.ylabel(y_label)
    plt.xticks(rotation=15)
    plt.tight_layout()
    plt.show()

bar_chart("Average Waiting Time by Algorithm", "Time Units", avg_wait)
bar_chart("Makespan by Algorithm", "Time Units", makespan)
bar_chart("Total CPU Execution Cost by Algorithm", "Cost", cpu_cost)
bar_chart("Average VM Utilization by Algorithm", "Utilization (%)", vm_util)
