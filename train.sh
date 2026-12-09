module load gcc
LOG=train5.log
ARGS="-x 100000 -t 16 -v 8 -mX 50000 -b 1 -bs 128 -n 1e-3 -d adam -mT 2000 -p 0.5 -j 16 -i ./params/qFunction205.model -o ./paramsOld/qFunction --outOffset 206"
