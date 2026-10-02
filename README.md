# 大数据管理与分析 实验代码

山东大学人工智能学院 ·《大数据管理与分析》课程实验代码仓库。

## 实验环境

- 操作系统：Ubuntu 22.04.5 LTS（VirtualBox 虚拟机）
- Java：OpenJDK 1.8.0_502
- Hadoop：3.3.6（伪分布式，HDFS + YARN）
- HDFS：`hdfs://localhost:9000`

## 目录结构

```
exp1/
├── hdfs-api/
│   └── HDFSFileAPI.java      # HDFS Java API 综合操作（10 项功能）
└── mapreduce/
    ├── Merge.java            # 样例1：文件合并去重
    ├── Sort.java             # 样例2：整数排序
    ├── GrandChild.java       # 样例3：祖孙关系挖掘
    └── data/                 # 三个样例的输入数据
```

## 编译与运行

### 1. HDFS Java API

```bash
cd exp1/hdfs-api
javac -cp $(hadoop classpath) HDFSFileAPI.java
java -cp .:$(hadoop classpath) HDFSFileAPI <操作> [参数...]
```

支持的操作：`upload`、`download`、`cat`、`info`、`lsdir`、`touch`、`rmfile`、`mkdir`、`rmdir`、`append`、`rm`、`mv`。

### 2. MapReduce

```bash
cd exp1/mapreduce
javac -cp $(hadoop classpath) Merge.java Sort.java GrandChild.java
jar cf mr-examples.jar Merge*.class Sort*.class GrandChild*.class

hadoop jar mr-examples.jar Merge     <input> <output>
hadoop jar mr-examples.jar Sort      <input> <output>
hadoop jar mr-examples.jar GrandChild <input> <output>
```

运行结果可用 `hdfs dfs -cat <output>/part-r-00000` 查看。
