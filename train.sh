LOG=train3.log
ARGS="-x 100000 -t 16 -v 8 -mX 50000 -b 1 -bs 128 -n 1e-4 -mT 2000 -p 0.5 -j 16 -o ./params3/qFunction --pretrain /projectnb/cs440/materials/chess/data/gameStates.csv"
#ARGS="-x 3 -t 16 -v 8 -mX 50000 -b 1 -bs 128 -n 1e-4 -mT 2000 -p 0.5 -j 16 -i ./params3/qFunctionPretrain.model -o ./params3/qFunction"
