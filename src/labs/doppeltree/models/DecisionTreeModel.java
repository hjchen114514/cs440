package labs.doppeltree.models;


// SYSTEM IMPORTS
import edu.bu.jmat.Matrix;
import edu.bu.jmat.Pair;
import edu.bu.labs.doppeltree.features.*;
import edu.bu.labs.doppeltree.enums.*;
import edu.bu.labs.doppeltree.models.Model;


// JAVA PROJECT IMPORTS
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


public class DecisionTreeModel
    extends Model
{
    // an abstract Node type. This is extended to make Interior Nodes and Leaf Nodes
    public static abstract class Node
        extends Object
    {

        // the dataset that was used to construct this node
        private Matrix X;
        private Matrix y_gt;
        private FeatureHeader featureHeader;

        public Node(final Matrix X,
                    final Matrix y_gt,
                    final FeatureHeader featureHeader)
        {
            this.X = X;
            this.y_gt = y_gt;
            this.featureHeader = featureHeader;
        }

        public final Matrix getX() { return this.X; }
        public final Matrix getY() { return this.y_gt; }
        public final FeatureHeader getFeatureHeader() { return this.featureHeader; }

        // a method to get the majority class (i.e. the most popular class) from ground truth.
        public int getMajorityClass(final Matrix X,
                                    final Matrix y_gt)
        {
            Pair<Matrix, Matrix> uniqueYGtAndCounts = y_gt.unique();
            Matrix uniqueYGtVals = uniqueYGtAndCounts.first();
            Matrix counts = uniqueYGtAndCounts.second();

            // find the argmax of the counts
            int rowIdxOfMaxCount = -1;
            double maxCount = Double.NEGATIVE_INFINITY;

            for(int rowIdx = 0; rowIdx < counts.getShape().numRows(); ++rowIdx)
            {
                if(counts.get(rowIdx, 0) > maxCount)
                {
                    rowIdxOfMaxCount = rowIdx;
                    maxCount = counts.get(rowIdx, 0);
                }
            }

            return (int)uniqueYGtVals.get(rowIdxOfMaxCount, 0);
        }

        // an abstract method to predict the class for this example
        public abstract int predict(final Matrix x);

        // an abstract method to get the datasets that each child node should be built from
        public abstract List<Pair<Matrix, Matrix> > getChildData() throws Exception;

    }

    // leaf node type
    public static class LeafNode
        extends Node
    {

        // a leaf node has the class label inside it
        private int predictedClass;

        public LeafNode(final Matrix X,
                        final Matrix y_gt,
                        final FeatureHeader featureHeader)
        {
            super(X, y_gt, featureHeader);
            this.predictedClass = this.getMajorityClass(X, y_gt);
        }

        @Override
        public int predict(final Matrix x)
        {
            // predict the class (an integer)
            return this.predictedClass;
        }

        // leaf nodes have no children
        @Override
        public List<Pair<Matrix, Matrix> > getChildData() throws Exception { return null; }

    }

    // interior node type
    public static class InteriorNode
        extends Node
    {

        // the column index of the feature that this interior node has chosen
        private int             featureIdx;

        // the type (continuous or discrete) of the feature this interior node has chosen
        private FeatureType     featureType;

        // when we're processing a discrete feature, it is possible that even though that discrete feature
        // can take on any value in its domain (for example, like 5 values), the data we have may not contain
        // all of those values in it. Therefore, whenever we want to predict a test point, it is possible
        // that the test point has a discrete value that we haven't seen before. When we encounter such scenarios
        // we should predict the majority class (aka assign an "out-of-bounds" leaf node)
        private int             majorityClass;

        // the values of the feature that identify each child
        // if the feature this node has chosen is discrete, then |splitValues| = |children|
        // if the feature this node has chosen is continuous, then |splitValues| = 1 and |children| = 2
        private List<Double>    splitValues; 
        private List<Node>      children;

        // what features are the children of this node allowed to use?
        // this is different if the feature this node has chosen is discrete or continuous
        private Set<Integer>    childColIdxs;

        public InteriorNode(final Matrix X,
                            final Matrix y_gt,
                            final FeatureHeader featureHeader,
                            final Set<Integer> availableColIdxs)
        {
            super(X, y_gt, featureHeader);
            this.splitValues = new ArrayList<Double>();
            this.children = new ArrayList<Node>();
            this.majorityClass = this.getMajorityClass(X, y_gt);

            // make a deepcopy of the set that is given to us....we need to potentially remove stuff from this
            // so don't use a shallow copy and risk messing up parent nodes (with a shared shallow copy)!
            this.childColIdxs = new HashSet<Integer>(availableColIdxs);

            // quite a lot happens in this method.
            // this method will figure out which feature (amongst all the ones that we are allowed to see)
            // has the "best" quality (as measured by info gain). It will also populate the field 'this.splitValues'
            // with the correct values for that feature.
            // (side note: this is why this method is being called *after* this.splitValues is initialized)
            this.featureIdx = this.pickBestFeature(X, y_gt, availableColIdxs);
            this.featureType = this.getFeatureHeader().getFeature(this.getFeatureIdx()).getFeatureType();

            // once we know what feature this node has, we need to remove that feature from our children
            // if that feature is discrete.
            // we made a deepcopy of the set so we're all good to in-place remove here.
            if(this.getFeatureType().equals(FeatureType.DISCRETE))
            {
                this.getChildColIdxs().remove(this.getFeatureIdx());
            }
        }

        //------------------------ some getters and setters (cause this is java) ------------------------
        public int getFeatureIdx() { return this.featureIdx; }
        public final FeatureType getFeatureType() { return this.featureType; }

        private List<Double> getSplitValues() { return this.splitValues; }
        private List<Node> getChildren() { return this.children; }

        public Set<Integer> getChildColIdxs() { return this.childColIdxs; }
        public int getMajorityClass() { return this.majorityClass; }
        //-----------------------------------------------------------------------------------------------

        // make sure we add children in the correct order when we use this!
        public void addChild(final Node n) { this.getChildren().add(n); }

        private double getEntropy(final Matrix y){//helper function for H(X), input is a dataset
            Matrix counts = y.unique().second();
            double numRows = y.getShape().numRows();
            double entropy = 0.0;
            for(int rowIdx = 0; rowIdx < counts.getShape().numRows(); ++rowIdx){//the sum part
                double pr = counts.get(rowIdx, 0) / numRows;
                entropy -= pr * (Math.log(pr) / Math.log(2));
            }
            return entropy;
        }


        private int pickBestFeature(final Matrix X, final Matrix y_gt,final Set<Integer> availableColIdxs){
            /*
            Intuition:

            try: 
            int bestFeature=-1
            double bestFeatureIG= -double(inf)
            Matrix bestSplitVals; to store the split vals
            H(Y)= for all class in Y: - sum of Pr(Y==class) * log (Pr(Y==class)); log is base 2
            For each f_idx in availableColIdxs:
                H(Y|f), bestSplitVals= getConditionalEntropy(X, y_gt, f_idx)
                IG=H(Y)-H(Y|f)
                if IG>BestFeatureIG: update BestFeature to f_idx and BestfeatureIG to IG
            
            this.splitValues=bestSplitVals
            return BestFeature
            
            catch: the error throw by getconditionalEntropy
            */

            try{
                int bestFeature = -1;
                double bestFeatureIG = Double.NEGATIVE_INFINITY;
                Matrix bestSplitVals = null;

                double hY = this.getEntropy(y_gt);

                for(Integer fIdx : availableColIdxs){
                    Pair<Double, Matrix> hYGivenFSplitVals = this.getConditionalEntropy(X, y_gt, fIdx);
                    double ig = hY - hYGivenFSplitVals.first();//first is the H(Y|f), second is the splitvals

                    if(ig > bestFeatureIG){
                        bestFeature = fIdx;
                        bestFeatureIG = ig;
                        bestSplitVals = hYGivenFSplitVals.second();
                    }
                }

                for(int rowIdx = 0; rowIdx < bestSplitVals.getShape().numRows(); ++rowIdx){
                    this.getSplitValues().add(bestSplitVals.get(rowIdx, 0));
                }

                return bestFeature;
            } catch(Exception e){
                throw new RuntimeException(e);
            }
        }

        private Pair<Double, Matrix> getConditionalEntropy(final Matrix X,final Matrix y_gt, final int colIdx) throws Exception{
            /*
            Intuition:
            X is the dataset contains all feature values of each row/data
            y_gt contains the ground truth class of each row/data in a col matrix
            colIdx is the index of a col/feature we are testing

            So the goal of this method is to compute the conditional entropy of the chosen feature:
            
            note: H(X)= for all x from X: -sum of Pr(X==x) * log(Pr(X==x)) ; log is base 2
            double H(Y|f);
            1. determine whether the feature is discrete or continous so we can compute the entropy
            - if discrete: for all v in f, H(Y|f)= sum of all Pr(f==v) * H(Y|f==v); f is feature
            H(Y|f==v): - sum of all y in Y: Pr(Y==y|f==v) * Log2(Pr(Y==y|f==v)); y is a class in Classes()
            - else (continous): 
            sort the ground truth for class and feature value of each row by feature value descending or ascending don't matter; choose ascending here 
            then we iterate the rows, when the grouth truth change from row1 to row2, we consider the mean between row1 and row2 as a split to test later; add that split to the testing set T
            thus, H(Y|f)= argmin of all t from T: Pr(f<=t) * H(Y|f<=t) + Pr(f>t)*H(Y|f>t)
            H(Y|f<=t)= -sum of all y in Y: Pr(Y==y|f<=t)*Log2(Pr(Y==y|f<=t));
            H(Y|f>t)= -sum of all y in Y: Pr(Y==y|f>t)*Log2(Pr(Y==y|f>t));
            
            Matrix splitVals= by appending each unique value from this feature for discrete features, 
                for continuous ones, just include the split value when you found it using argmin

            throw some exception if some error 

            return the Pari<H(Y|f), splitVals>

            */

            FeatureType featureType = this.getFeatureHeader().getFeature(colIdx).getFeatureType(); // get feature type
            double numRows = X.getShape().numRows(); //gte num of rows

            if(featureType.equals(FeatureType.DISCRETE)){ //if is discrete feature
                Matrix splitVals = X.getCol(colIdx).unique().first();//get all unique splitvals

                double hYGivenF = 0.0; //H(Y|F)
                for(int rowIdx = 0; rowIdx < splitVals.getShape().numRows(); ++rowIdx) //for each row
                {
                    double v = splitVals.get(rowIdx, 0);//get feature val
                    Matrix yGivenV = y_gt.filterRows(X.getRowMaskEq(v, colIdx));//H(Y|f==v)

                    double prfv = yGivenV.getShape().numRows() / numRows;//Pr(f==v)
                    hYGivenF += prfv * this.getEntropy(yGivenV); //H(Y|f==v)
                }

                return new Pair<Double, Matrix>(hYGivenF, splitVals);
            }else if(featureType.equals(FeatureType.CONTINUOUS)){//if continuous
                List<Integer> sortedRowIdxs = new ArrayList<Integer>();//sort the row by feature vals ascending
                for(int rowIdx = 0; rowIdx < (int)numRows; ++rowIdx){
                    sortedRowIdxs.add(rowIdx);
                }
                sortedRowIdxs.sort((r1, r2) -> Double.compare(X.get(r1, colIdx), X.get(r2, colIdx)));//r1 and r2 are row indexs, sorted by ascendingly

                Pair<Matrix, Matrix> classesAndCounts = y_gt.unique();//for counting the unique classes
                Matrix classes = classesAndCounts.first();//class
                Matrix totalCounts = classesAndCounts.second();//count
                int numClasses = classes.getShape().numRows();//total number of classes

                double[] leCounts = new double[numClasses];// count how many f<=t

                double minHYGivenF = Double.POSITIVE_INFINITY;//this is the result from argmin
                double bestT = 0.0;
                boolean foundT = false;

                for(int i = 0; i + 1 < sortedRowIdxs.size(); ++i){//for each row
                    int row1 = sortedRowIdxs.get(i);
                    int row2 = sortedRowIdxs.get(i + 1);
                    
                    for(int c = 0; c < numClasses; ++c){
                        if(classes.get(c, 0) == y_gt.get(row1, 0)) { leCounts[c] += 1; }//if the class of row1 and row2 are the same, then f<=t+=1
                    }

                    double f1 = X.get(row1, colIdx);
                    double f2 = X.get(row2, colIdx);

                    if(y_gt.get(row1, 0) != y_gt.get(row2, 0) && f1 != f2){
                        double t = (f1 + f2) / 2.0;//get splitval of the midpoint
                        double numLeT = i + 1;
                        double numGtT = numRows - numLeT;

                        // H(Y|f<=t) and H(Y|f>t) = - sum over classes of Pr * log2(Pr), using the counts on each side
                        double hLeT = 0.0;//H(Y|f<=t)
                        double hGtT = 0.0;//H(Y|f>t)
                        for(int c = 0; c < numClasses; ++c){
                            double prLe = leCounts[c] / numLeT;//probability of class c given f<=t
                            double prGt = (totalCounts.get(c, 0) - leCounts[c]) / numGtT;//probability of class c given f>t
                            if(prLe > 0) { hLeT -= prLe * (Math.log(prLe) / Math.log(2)); }
                            if(prGt > 0) { hGtT -= prGt * (Math.log(prGt) / Math.log(2)); }
                        }

                        double hYGivenT = (numLeT / numRows) * hLeT + (numGtT / numRows) * hGtT;//H(Y|f)=Pr(f<=t)*H(Y|f<=t)+Pr(f>t)*H(Y|f>t)
                        if(hYGivenT < minHYGivenF){
                            minHYGivenF = hYGivenT;//update
                            bestT = t;
                            foundT = true;
                        }
                    }
                }

                if(!foundT){
                    return new Pair<Double, Matrix>(this.getEntropy(y_gt), Matrix.zeros(0, 1));//if cannot find a t, just get the entropy of y_gt and return a empty matrix
                }

                return new Pair<Double, Matrix>(minHYGivenF, Matrix.full(1, 1, bestT));//return the best t as a 1x1 matrix if found a t
            }

            throw new Exception("Something is wrong in getConditionalEntropy");
        }

        @Override
        public int predict(final Matrix x){
            /*
            Intuition:
            I believe x is a row vector/piece of data of all feature values filled

            int f_idx= getFeatureIdx()
            double f_val= x.get(0,f_idx); get the feature value
            if discrete feature:
                for val, index in enumerate(splitvalues):
                    if val==f_val:
                        return children.get(index).predict(x); will get the majority class at leaf node when reached, so the same method name
                return this.majorityClass
            else: continous
                if f_val<this.splitval: return children.get(0).predict(x)
                else: return children.get(1).predict(x)
            */
            int fIdx = this.getFeatureIdx();
            double fVal = x.get(0, fIdx);

            if(this.getFeatureType().equals(FeatureType.DISCRETE)){
                for(int index = 0; index < this.getSplitValues().size(); ++index){
                    if(this.getSplitValues().get(index).doubleValue() == fVal){
                        return this.getChildren().get(index).predict(x); //keep recursing until we reach a leaf node which will return the majority class
                    }
                }
                return this.getMajorityClass();//for those who is not seen in training
            }else{//if continuous
                if(fVal <= this.getSplitValues().get(0)){
                    return this.getChildren().get(0).predict(x);
                }else{
                    return this.getChildren().get(1).predict(x);
                }
            }
        }

        @Override
        public List<Pair<Matrix, Matrix> > getChildData() throws Exception{
            /*
            Intuition:
            
            List<Pair<Matrix, Matrix>> result; for each v in feature chosen: is a pair of 
            <X with rows that has feature value v from f_idx with all other features
            , y_gt with rows that has feature value v from f_idx and the ground truth class>

            int f_idx= getFeatureIdx()
            List <double> splitvals= getSplitValues()
            
            if discrete:
                for v in splitvals:
                    x_rows=rows of X that has feature value v from f_idx with all features cols
                    y_rows=rows of y_gt with rows that has feature value from f_idx will all feature cols
                    result.append(pairs of x_rows, y_rows)
            else:
                x_rows= x.getRowMasLe(t,f_idx)
                y_rows= y_gt.getRowMaskLe(t,f_idx)
                result.append(pairs of x_rows, y_rows)
                x_rows= x.getRowMasGt(t,f_idx)
                y_rows= y_gt.getRowMaskGt(t,f_idx)
                result.append(pairs of x_rows, y_rows)
            
            throw some exception if error happen
            return result
            */
            List<Pair<Matrix, Matrix> > result = new ArrayList<Pair<Matrix, Matrix> >();

            int fIdx = this.getFeatureIdx();
            List<Double> splitVals = this.getSplitValues();
            Matrix X = this.getX();
            Matrix y_gt = this.getY();

            if(this.getFeatureType().equals(FeatureType.DISCRETE)){
                for(double v : splitVals){//one child per split value, same order as splitVals
                    Matrix mask = X.getRowMaskEq(v, fIdx);//for discrete, it is just eq
                    result.add(new Pair<Matrix, Matrix>(X.filterRows(mask), y_gt.filterRows(mask)));
                }
            }else if(!splitVals.isEmpty()){
                double t = splitVals.get(0);
                Matrix leMask = X.getRowMaskLe(t, fIdx);
                result.add(new Pair<Matrix, Matrix>(X.filterRows(leMask), y_gt.filterRows(leMask)));
                Matrix gtMask = X.getRowMaskGt(t, fIdx);
                result.add(new Pair<Matrix, Matrix>(X.filterRows(gtMask), y_gt.filterRows(gtMask)));
            }
            return result;
        }

    }

    private Node root;//to remeber where the root is

    public DecisionTreeModel(final FeatureHeader featureHeader){
        super(featureHeader);
        this.root = null;
    }

    public Node getRoot() { return this.root; }
    private void setRoot(Node n) { this.root = n; }

    private Node dfsBuild(Matrix X, Matrix y_gt, Set<Integer> availableColIdxs) throws Exception {
        /*
        Intuition:
        If y(y_gt.unique().first().length==1: return a leaf node(x, y_gt, featureHeader)
        If availableColIdxs is empty: return a leaf node(x, y_gt, featureHeader)
        InteriorNode node= new InteriorNode(X, y_gt, featureHeader, availableColIdxs)
        List<Pair<Matrix, Matrix>> childData= node.getChildData()
        If childData is empty: return a leaf node(x, y_gt, featureHeader)
        for each childataa in childData:
            Node child= dfsBuild(childataa.first(), childataa.second(), node.getChildColIdxs())
            node.addChild(child)
        return node 

        Pruning Intuition:
        i can do whether pre completion or post completion pruning
        1. Pre completing is easier to implment, but hard to determine the hyper parameters
        - minimum info gain
        - depth of the tree
        2. Post completion, there are top down or bottom up pruning
        - Top down: Pessimistic: iterate through a children, calculate the generalization error difference, but how to calculate this
        - Bottom Up:
            - Reduced error pruning, use validaton data to generate generalizaton error
            - Minimum Error Pruning, build sequence of trees without one subtree and measure the rror
            - Minimum Cost Complexity Pruning, the same as MEP, but picking subtrees to remove by minmizing error per number of leaves
        
        We do REP:
        1. In train(): first 80% of rows -> Xtrain, ytrain; last 20% -> Xval, yval
        2. root = dfsBuild(Xtrain, ytrain, allColIdxs)
        3. root = prune(root, Xval, yval); setRoot(root)
        4. Node prune(node, Xval, yval):
        - if node is a leaf: return node
        - split Xval, yval the same way getChildData does (Eq for discrete, Le/Gt for continuous); skip empty subsets
        - for each child i: children[i] = prune(children[i], its val rows)
        - subtreeCost = cost of node.predict on Xval rows; leafCost = cost of LeafNode(node.getX(), node.getY()) on the same rows
        - cost = C * (doppelgangers predicted human) + (humans predicted doppelganger)
        - if leafCost <= subtreeCost: return the leaf, else return node
        */

        if(y_gt.unique().first().getShape().numRows() == 1){
            return new LeafNode(X, y_gt, this.getFeatureHeader());
        }

        if(availableColIdxs.isEmpty()){
            return new LeafNode(X, y_gt, this.getFeatureHeader());
        }

        InteriorNode node = new InteriorNode(X, y_gt, this.getFeatureHeader(), availableColIdxs);

        List<Pair<Matrix, Matrix> > childData = node.getChildData();

        if(childData.isEmpty()){
            return new LeafNode(X, y_gt, this.getFeatureHeader());
        }

        for(Pair<Matrix, Matrix> xRowsAndYRows : childData){
            Node child = this.dfsBuild(xRowsAndYRows.first(), xRowsAndYRows.second(), node.getChildColIdxs());
            node.addChild(child);
        }

        return node;
    }

    private Node prune(Node node, Matrix Xval, Matrix yval) throws Exception{ //basically go recursively to the bottom of the tree and then bottom up 
        if(node instanceof LeafNode){
            return node;//leaf nodes
        }

        InteriorNode interior = (InteriorNode)node;//type cast
        LeafNode leaf = new LeafNode(interior.getX(), interior.getY(), this.getFeatureHeader());//a new leaf node if is pruned

        if(Xval.getShape().numRows() == 0){
            return leaf;//no validation rows reach here: leafCost = subtreeCost = 0, tie goes to the leaf
        }

        int fIdx = interior.getFeatureIdx();
        List<Double> splitVals = interior.getSplitValues();
        List<Matrix> masks = new ArrayList<Matrix>();//one mask per child
        if(interior.getFeatureType().equals(FeatureType.DISCRETE)){//discrete
            for(double v : splitVals){
                masks.add(Xval.getRowMaskEq(v, fIdx));//same split as getChildData: eq for discrete
            }
        }else{//continous
            masks.add(Xval.getRowMaskLe(splitVals.get(0), fIdx));//child 0: f<=t
            masks.add(Xval.getRowMaskGt(splitVals.get(0), fIdx));//child 1: f>t
        }

        for(int i = 0; i < masks.size(); ++i){
            Matrix mask = masks.get(i); //the validation data taht goes to the child picked
            Node child = interior.getChildren().get(i);
            if(mask.sum().item() == 0){//if there are no data from this feature val in the validation set. 
                interior.getChildren().set(i, this.prune(child, Matrix.zeros(0, Xval.getShape().numCols()), Matrix.zeros(0, 1)));//then prune it lmao
            }else{
                interior.getChildren().set(i, this.prune(child, Xval.filterRows(mask), yval.filterRows(mask)));//other wise see whether prune or no
            }
        }

        double subtreeCost = this.getCost(interior, Xval, yval);//cost of keeping the subtree
        double leafCost = this.getCost(leaf, Xval, yval);//cost of pruned
        if(leafCost <= subtreeCost){
            return leaf;//PRUNED
        }
        return interior;//NOT PRUNED
    }

    private double getCost(Node node, Matrix Xval, Matrix yval){ // I AM GETTING 100!
        double weight = 10.0;//weight for admitting a fake person
        double errors = 0.0;//e(D): number of validation rows predicted wrong

        for(int rowIdx = 0; rowIdx < Xval.getShape().numRows(); ++rowIdx){
            int prediction = node.predict(Xval.getRow(rowIdx));//prediction result
            int gt = (int)yval.get(rowIdx, 0);//gt 
            if(prediction == 1 && gt == 0){//FalsePostive
                errors += weight;
            }else if(prediction == 0 && gt == 1){//TrueNegative
                errors += 1.0;
            }
        }
        return errors + 0.5 * this.getNumLeaves(node);
    }

    private int getNumLeaves(Node node){
        if(node instanceof LeafNode){
            return 1;
        }
        int numLeaves = 0;
        for(Node child : ((InteriorNode)node).getChildren()){
            numLeaves += this.getNumLeaves(child);//add numleaves
        }
        return numLeaves;
    }

    // did this for you, feel free to change the printouts if you want
    @Override
    public void train(final Matrix trainFeatures,
                      final Matrix trainGroundTruth)
    {
        System.out.println("DecisionTree.fit: X.shape=" + trainFeatures.getShape() +
            " y_gt.shape=" + trainGroundTruth.getShape());
        try
        {
            Set<Integer> allColIdxs = new HashSet<Integer>();
            for(int colIdx = 0; colIdx < trainFeatures.getShape().numCols(); ++colIdx)
            {
                allColIdxs.add(colIdx);
            }
            int numRows = trainFeatures.getShape().numRows();
            int numCols = trainFeatures.getShape().numCols();
            int numTrainRows = (int)(numRows * 0.8);//first 80% of rows build the tree, last 20% are validation
            Matrix Xtrain = trainFeatures.getSlice(0, numTrainRows, 0, numCols);
            Matrix ytrain = trainGroundTruth.getSlice(0, numTrainRows, 0, 1);

            Matrix Xval = trainFeatures.getSlice(numTrainRows, numRows, 0, numCols);
            Matrix yval = trainGroundTruth.getSlice(numTrainRows, numRows, 0, 1);

            Node root = this.dfsBuild(Xtrain, ytrain, allColIdxs);
            root = this.prune(root, Xval, yval);
            this.setRoot(root);
        } catch(Exception e)
        {
            e.printStackTrace();
            System.exit(-1);
        }
    }

    // did this for you, feel free to change the printouts if you want
    @Override
    public int classify(final Matrix featureVec)
    {
        // class 0 means Human (i.e. not a zombie), class 1 means zombie
        System.out.println("DecisionTree.predict: x=" + featureVec);
        return this.getRoot().predict(featureVec);
    }
}
