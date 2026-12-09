#!/bin/bash -l

#$ -l h_rt=11:00:00
#$ -m ea
#$ -N chessTrainFINALE
#$ -j y
#$ -pe omp 16
#$ -l cpu_arch="cascadelake|icelake|sapphirerapids|emeraldrapids|graniterapids|genoa|turin"

echo "=========================================================="
echo "Start date : $(date)"
echo "Job name : $JOB_NAME"
echo "Job ID : $JOB_ID  $SGE_TASK_ID"
echo "=========================================================="

NUM_CORES=16   # number of CPUs to pin to. Note set this to the number of cores you ask for

TOTAL_CPUS=$(grep -c "^processor" /proc/cpuinfo 2>/dev/null || echo 1)
CPU_LIST=$(seq 0 $((TOTAL_CPUS-1)) | shuf | head -n "$NUM_CORES" | paste -sd, -)
echo "CPU list : $CPU_LIST"


module load java/21.0.4
module load gcc #stockfish needs this, piazza

#java -cp "./lib/*:." src.pas.chess.ParallelTrain -x 3 -t 16 -v 8 -mX 50000 -b 1 -bs 128 -n 1e-3 -d adam -mT 1000 -p 0.5 -j 8 | tee test.log
#java -cp "./lib/*:." src.pas.chess.ParallelTrain -x 100000 -t 16 -v 8 -mX 50000 -b 1 -bs 128 -n 1e-3 -d adam -mT 1000 -p 0.5 -j 8 | tee train.log
#java -cp "./lib/*:." src.pas.chess.ParallelTrain -x 100000 -t 60 -v 60 -mX 50000 -b 1 -bs 128 -n 1e-3 -d adam -mT 2000 -p 0.5 -j 60 -i ./params/qFunction205.model --outOffset 206 | tee train2.log

touch go 
while true; do 
    if [ -f go ]; then
        rm -f go stop 
        source train.sh 
        if javac -cp "./lib/*:." @chess.srcs; then 
            taskset -c "$CPU_LIST" java -cp "./lib/*:." src.pas.chess.ParallelTrain $ARGS > >(tee -a "$LOG") &
            JAVA_PID=$!
            while kill -0 "$JAVA_PID" 2>/dev/null; do #while java is still running
                if [ -f stop ]; then 
                    rm -f stop
                    kill "$JAVA_PID"
                fi
                sleep 30
            done
        else
            echo "javac failed: fix the code, then touch go"
        fi
        echo "Waiting for go..."
    fi
    sleep 30
done
