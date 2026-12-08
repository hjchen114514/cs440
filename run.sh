#!/bin/bash -l

#$ -l h_rt=24:00:00
#$ -m ea
#$ -N chessTrain
#$ -j y
#$ -pe omp 64

START=$(date +%s)
echo "=========================================================="
echo "Start date : $(date)"
echo "Job name : $JOB_NAME"
echo "Job ID : $JOB_ID  $SGE_TASK_ID"
echo "=========================================================="

module load java/21.0.4

javac -cp "./lib/*:." @chess.srcs

#java -cp "./lib/*:." src.pas.chess.ParallelTrain -x 3 -t 16 -v 8 -mX 50000 -b 1 -bs 128 -n 1e-3 -d adam -mT 1000 -p 0.5 -j 8 | tee test.log
#java -cp "./lib/*:." src.pas.chess.ParallelTrain -x 100000 -t 16 -v 8 -mX 50000 -b 1 -bs 128 -n 1e-3 -d adam -mT 1000 -p 0.5 -j 8 | tee train.log
java -cp "./lib/*:." src.pas.chess.ParallelTrain -x 100000 -t 60 -v 60 -mX 50000 -b 1 -bs 128 -n 1e-3 -d adam -mT 2000 -p 0.5 -j 60 -i ./params/qFunction205.model --outOffset 206 | tee train2.log

END=$(date +%s)
echo "End date : $(date)"
echo "Run time : $(((END-START)/3600))h $(( (END-START)%3600/60 ))m $(( (END-START)%60 ))s"
echo "Next outOffset : $(( $(ls params | wc -l) + 1 ))"

