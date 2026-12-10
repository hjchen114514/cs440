module load gcc
LOG=trainLast.log
ARGS="-x 100000 -t 16 -v 8 -mX 50000 -b 1 -bs 128 -n 1e-3 -d adam -mT 5000 -p 0.5 -j 16 -i ./paramsOld/qFunction222.model -o ./paramsOld2/qFunction --outOffset 227"
