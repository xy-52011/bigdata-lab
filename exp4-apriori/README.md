# 实验四：并行化数据挖掘算法设计

## 实验内容

本实验实现 Apriori 频繁项集挖掘算法，并分别提供非并行单机版与 Hadoop 伪分布式并行版：

- `serial/apriori_serial.py`：纯 Python 单机实现，顺序扫描交易并统计候选项集支持度。
- `parallel/mapper.py`、`parallel/reducer.py`：Hadoop Streaming MapReduce 程序，在各层并行完成候选项集计数。
- `parallel/parallel_driver.py`：并行版驱动程序，负责上传交易数据到 HDFS、逐层提交 MapReduce 作业并汇总频繁项集。
- `run_experiment.py`：依次运行串行版与并行版，比较结果文件并记录运行时间与 SHA256 校验值。

## 数据集

`data/transactions.txt` 包含 120 条购物交易、10 个商品项，由固定随机种子 42 生成；实验最小支持度为 12。

## 运行环境

- Ubuntu 22.04.5 LTS
- Hadoop 3.3.6 伪分布式（HDFS + YARN）
- Python 3.10
- OpenJDK 1.8

## 运行步骤

```bash
source ~/hadoop_env.sh
start-dfs.sh
start-yarn.sh
python3 run_experiment.py
```

## 实验结果

串行版与并行版均得到 39 个频繁项集；两份结果文件 SHA256 相同，`IDENTICAL=True`。
