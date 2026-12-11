# Cobertura de MerLabCore

En qué paso del [grupo E](ROADMAP.md) entra cada clase pública y cada demo de MerLabCore (`com.merlab:merlab-core:0.4.0-SNAPSHOT`, commit `a759000`). No falta ninguna: 437 clases públicas, 296 demos del catálogo y 11 demos que el catálogo no lista (marcadas con `*`).

Las clases internas y las no públicas van con la clase que las usa. Todas, 956, se cargan en la prueba E1.6. La prueba E1.7 compara esta lista con el jar.

## E2 · Motor RPN y sesiones

| Paso | Clases públicas | Demos |
|---|---|---|
| E2.1 | `com.merlab.signals.core.Signal`<br>`com.merlab.signals.core.Complex`<br>`com.merlab.signals.experimental.core.ComplexWithAccessorsAlternative`<br>`com.merlab.signals.data.DataSet` | — |
| E2.3 | `com.merlab.signals.rpn.RPNEngine`<br>`com.merlab.signals.rpn.RPNOperation`<br>`com.merlab.signals.rpn.RPNOperationProfiles` | — |
| E2.4 | `com.merlab.signals.rpn.RPNParser`<br>`com.merlab.signals.rpn.RPNStack`<br>`com.merlab.signals.rpn.RPNSignalFacade`<br>`com.merlab.signals.rpn.TestUtil`<br>`com.merlab.signals.core.SignalStack` | — |

## E4 · Catálogo, demos y forma común de ejecutar algoritmos

| Paso | Clases públicas | Demos |
|---|---|---|
| E4.1 | `com.merlab.signals.miniserver.AlgorithmCatalog`<br>`com.merlab.signals.miniserver.AlgorithmDescriptor`<br>`com.merlab.signals.miniserver.AlgorithmStatus` | — |
| E4.4 | `com.merlab.signals.miniserver.MerLabCoreMiniServer` | — |
| E4.5 | `com.merlab.signals.miniserver.PlotlyCapture` | — |
| E4.7 | `com.merlab.signals.ml.KMeansProcessor2` | `KMeans`, `KNNCentroids`, `KNNCentroids2` |

## E5 · Operaciones RPN, una por una

| Paso | Clases públicas | Demos |
|---|---|---|
| E5.1 | `com.merlab.signals.rpn.AddOp`<br>`com.merlab.signals.rpn.SubtractOp`<br>`com.merlab.signals.rpn.MultiplyOp`<br>`com.merlab.signals.rpn.DivideOp` | `RPNParser`, `RPNEngine`, `RPNEngine2` |
| E5.2 | `com.merlab.signals.rpn.AddPadWithZerosOp`<br>`com.merlab.signals.rpn.BinaryLengthModeOp`<br>`com.merlab.signals.rpn.RPNAlignmentPolicy`<br>`com.merlab.signals.math.AlignmentPolicy`<br>`com.merlab.signals.experimental.rpn.AddOpSimpleAlternative`<br>`com.merlab.signals.experimental.rpn.AddPadWithZerosManualAlternative`<br>`com.merlab.signals.experimental.rpn.MultiplyOpSignalOnlyAlternative`<br>`com.merlab.signals.experimental.rpn.PadOpAlternative` | — |
| E5.3 | `com.merlab.signals.rpn.NormalizeOp`<br>`com.merlab.signals.rpn.ScaleOp`<br>`com.merlab.signals.rpn.ClampOp`<br>`com.merlab.signals.rpn.BlendOp` | — |
| E5.4 | `com.merlab.signals.rpn.DecimateOp`<br>`com.merlab.signals.rpn.InterpolateOp` | — |
| E5.5 | `com.merlab.signals.rpn.DerivativeOp`<br>`com.merlab.signals.rpn.IntegrateOp` | — |
| E5.6 | `com.merlab.signals.rpn.ConvolveOp`<br>`com.merlab.signals.rpn.ConvolveReversedOp`<br>`com.merlab.signals.rpn.ConvolveReversedWithStrideOp` | — |
| E5.7 | `com.merlab.signals.rpn.LowPassFilterOp`<br>`com.merlab.signals.rpn.HighPassFilterOp`<br>`com.merlab.signals.rpn.BandPassFilterOp` | — |
| E5.8 | `com.merlab.signals.rpn.FFTOp`<br>`com.merlab.signals.rpn.AutocorrelationOp` | `RPNUsage` |
| E5.9 | `com.merlab.signals.rpn.MovingAverageOp`<br>`com.merlab.signals.rpn.WeightedMovingAverageOp`<br>`com.merlab.signals.rpn.GaussianSmoothingOp` | — |
| E5.10 | `com.merlab.signals.rpn.MeanOp`<br>`com.merlab.signals.rpn.MedianOp`<br>`com.merlab.signals.rpn.MinOp`<br>`com.merlab.signals.rpn.MaxOp`<br>`com.merlab.signals.rpn.RangeOp` | — |
| E5.11 | `com.merlab.signals.rpn.VarianceOp`<br>`com.merlab.signals.rpn.StdDevOp`<br>`com.merlab.signals.rpn.SkewnessOp`<br>`com.merlab.signals.rpn.KurtosisOp` | — |
| E5.12 | `com.merlab.signals.rpn.ZeroCrossingRateOp`<br>`com.merlab.signals.rpn.LQROp` | — |
| E5.13 | `com.merlab.signals.rpn.GenerateSineOp`<br>`com.merlab.signals.rpn.GenerateSineAllOp`<br>`com.merlab.signals.rpn.GenerateNormalOp`<br>`com.merlab.signals.rpn.GenerateNormalConfiguredOp` | — |
| E5.14 | `com.merlab.signals.rpn.PlotOp` | `RPNSignalPlotSave` |
| E5.15 | `com.merlab.signals.rpn.SaveOp` | — |

## E6 · Señales: generar, procesar y medir

| Paso | Clases públicas | Demos |
|---|---|---|
| E6.1 | `com.merlab.signals.core.SignalGenerator`<br>`com.merlab.signals.core.AbstractSignalGenerator`<br>`com.merlab.signals.core.SignalProvider` | — |
| E6.2 | `com.merlab.signals.core.CustomSignalGenerator`<br>`com.merlab.signals.core.DistributionGenerator` | `Main` |
| E6.3 | `com.merlab.signals.core.SignalProcessor` | `PlotPersistPipeline` |
| E6.5 | `com.merlab.signals.core.StatisticalProcessor` | — |
| E6.6 | `com.merlab.signals.features.FeatureExtractor`<br>`com.merlab.signals.preprocessing.StandardScaler` | — |
| E6.7 | `com.merlab.signals.core.SignalManager`<br>`com.merlab.signals.core.SignalPipelineFacade` | `BasicPipeline`, `MinPipeline`, `Examples` |

## E7 · Gráficos, carga de datos y persistencia

| Paso | Clases públicas | Demos |
|---|---|---|
| E7.1 | `com.merlab.signals.core.SignalPlotter`<br>`com.merlab.signals.plot.SignalPlotter`<br>`com.merlab.signals.core.ChartType`<br>`com.merlab.signals.plot.ChartType` | `MultiStyleChart` |
| E7.2 | `com.merlab.signals.plot.PlotlyBrowserViewer`<br>`com.merlab.signals.plot.PlotlyTestApp`<br>`com.merlab.signals.plot.PlotlyTestApp2` | — |
| E7.3 | `com.merlab.signals.data.DataSetBuilder`<br>`com.merlab.signals.data.DataSetIO` | — |
| E7.4 | `com.merlab.signals.data.synthetic.SyntheticCirclesDataset`<br>`com.merlab.signals.data.synthetic.SyntheticCirclesLoader` | `SyntheticCircles` |
| E7.5 | `com.merlab.signals.data.DataLoader`<br>`com.merlab.signals.data.DataLoaderConfig`<br>`com.merlab.signals.data.DataLoaderFactory`<br>`com.merlab.signals.data.CSVDataLoader`<br>`com.merlab.signals.data.JSONDataLoader`<br>`com.merlab.signals.experimental.data.SimpleCSVDataLoader` | `RealData`, `RealDataFactory`, `RealDataJSON` |
| E7.6 | `com.merlab.signals.data.HTTPCSVDataLoader`<br>`com.merlab.signals.data.HTTPJSONDataLoader` | `RealDataHTTP` |
| E7.7 | `com.merlab.signals.data.HDF5DataLoader` | — |
| E7.8 | `com.merlab.signals.persistence.DatabaseConfig`<br>`com.merlab.signals.persistence.DatabaseManager`<br>`com.merlab.signals.persistence.SignalDatabaseLoader`<br>`com.merlab.signals.persistence.SignalPersistenceFacade`<br>`com.merlab.signals.data.DataSetDatabaseLoader`<br>`com.merlab.signals.experimental.data.SimpleDataSetDatabaseLoader` | `RealDataDBFactory`, `RealDataFromDB` |

## E8 · Redes neuronales básicas

| Paso | Clases públicas | Demos |
|---|---|---|
| E8.1 | `com.merlab.signals.nn.processor.ActivationFunction`<br>`com.merlab.signals.nn.processor.ActivationFunctions`<br>`com.merlab.signals.nn.processor.ELUActivation`<br>`com.merlab.signals.nn.processor.LeakyReLUActivation`<br>`com.merlab.signals.nn.processor.PReLUActivation` | — |
| E8.2 | `com.merlab.signals.nn.processor.VectorActivationFunction`<br>`com.merlab.signals.nn.processor.VectorActivationFunctions`<br>`com.merlab.signals.nn.distance.DistanceMetrics`<br>`com.merlab.signals.nn.processor.Mode` | — |
| E8.3 | `com.merlab.signals.nn.processor.Layer`<br>`com.merlab.signals.nn.processor.BatchNormLayer`<br>`com.merlab.signals.nn.processor.DropoutLayer` | — |
| E8.4 | `com.merlab.signals.nn.processor.NeuralNetworkProcessor`<br>`com.merlab.signals.nn.processor.DefaultNeuralNetworkProcessor`<br>`com.merlab.signals.nn.manager.NeuralNetworkManager`<br>`com.merlab.signals.nn.trainer.ModelTrainer`<br>`com.merlab.signals.nn.trainer.Trainer`<br>`com.merlab.signals.nn.trainer.Trainer2`<br>`com.merlab.signals.nn.trainer.TrainerFactory`<br>`com.merlab.signals.nn.trainer.TrainerFactory2` | — |
| E8.5 | `com.merlab.signals.nn.processor.ConfigPerceptronProcessor`<br>`com.merlab.signals.nn.trainer.PerceptronTrainer` | `BasicPerceptron`, `PERCEPTRON_TRAINED`, `LogicGateChart`, `LogicGateScatter` |
| E8.6 | `com.merlab.signals.nn.processor.LinearProcessor`<br>`com.merlab.signals.nn.model.RegressionModel`<br>`com.merlab.signals.nn.trainer.RegressionTrainer`<br>`com.merlab.signals.nn.trainer.LinearRegressionTrainer` | `BasicNN4` |
| E8.7 | `com.merlab.signals.nn.processor.LogisticRegressionProcessor`<br>`com.merlab.signals.nn.trainer.LogisticTrainer`<br>`com.merlab.signals.nn.trainer.BackpropLogisticTrainer`<br>`com.merlab.signals.nn.trainer.BackpropLogisticTrainer2`<br>`com.merlab.signals.nn.trainer.LegacyLogisticTrainerAdapter` | `LogReg2`, `LogRegEnh`, `LogRegLinear`, `LogRegRadial`, `LogRegSimple`, `LogRegSimple2`, `MedLogReg`, `MedLogReg2` |
| E8.8 | `com.merlab.signals.nn.processor.LayerLogisticRegressionProcessor`<br>`com.merlab.signals.nn.trainer.LayerLogisticTrainer`<br>`com.merlab.signals.nn.trainer.LayerBackpropLogisticTrainer` | `LogReg`, `LogRegEnh2` |
| E8.9 | `com.merlab.signals.nn.processor.MultiLayerPerceptronProcessor`<br>`com.merlab.signals.nn.trainer.MLPTrainer`<br>`com.merlab.signals.nn.trainer.BackpropMLPTrainer`<br>`com.merlab.signals.nn.trainer.TrainingResult`<br>`com.merlab.signals.nn.trainer.LegacyMLPTrainerAdapter` | `Autoencoder2D`, `XORMLP`, `XORMLPPlot` |
| E8.10 | — | `HousePriceReg`, `HousePriceReg12`, `HousePriceReg12b`, `HousePriceReg13`, `MLPReg1`, `MLPReg2`, `MLPReg3`, `MLPReg4`, `MLPReg5`, `MLPReg5b`, `MLPReg6`, `MLPReg7`, `MLPReg8`, `MLPReg9`, `MLPReg9CDN`, `MLPReg9CDN2`, `MLPReg9Inline`, `MLPReg12` |
| E8.11 | — | `MLPClass1`, `MLPClass10`, `MLPClass10b`, `MLPClass11`, `MLPClass11Log`, `MLPClass11Log2`, `MLPClass11Log3` |
| E8.12 | `com.merlab.signals.reporter.ModelInfo`<br>`com.merlab.signals.reporter.ModelReporter` | — |
| E8.13 | `com.merlab.signals.experimental.nn.processor.BasicIdentityActivationAlternative`<br>`com.merlab.signals.experimental.nn.processor.BasicLayerLogisticRegressionAlternative`<br>`com.merlab.signals.experimental.nn.processor.BasicLinearProcessorAlternative`<br>`com.merlab.signals.experimental.nn.processor.BasicPerceptronProcessorAlternative`<br>`com.merlab.signals.experimental.nn.processor.BasicReLUActivationAlternative`<br>`com.merlab.signals.experimental.nn.processor.BasicSigmoidActivationAlternative`<br>`com.merlab.signals.experimental.nn.processor.BasicTanhActivationAlternative` | — |
| E8.14 | `com.merlab.signals.experimental.nn.model.LinearRegressionModel`<br>`com.merlab.signals.experimental.nn.model.SimpleRegressionModel`<br>`com.merlab.signals.experimental.nn.trainer.LogisticRegressionTrainer`<br>`com.merlab.signals.experimental.nn.trainer.simple.ModelTrainer4`<br>`com.merlab.signals.experimental.nn.trainer.simple.SimpleLinearRegressionTrainer`<br>`com.merlab.signals.experimental.nn.trainer.simple.SimpleLinearRegressionTrainer2`<br>`com.merlab.signals.experimental.nn.trainer.simple.SimpleLinearRegressionTrainer3`<br>`com.merlab.signals.experimental.nn.trainer.simple.SimpleLinearRegressionTrainer4`<br>`com.merlab.signals.experimental.nn.trainer.simple.SimpleModelTrainer`<br>`com.merlab.signals.experimental.nn.trainer.simple.SimpleRegressionTrainer` | `BasicNN`, `BasicNN2`, `BasicNN3` |

## E9 · Clasificación clásica

| Paso | Clases públicas | Demos |
|---|---|---|
| E9.1 | `com.merlab.signals.ml.KNearestProcessor2`<br>`com.merlab.signals.ml.KNearestTrainer`<br>`com.merlab.signals.ml.KNearestTrainer2`<br>`com.merlab.signals.experimental.nn.trainer.KNearestTrainer`<br>`com.merlab.signals.experimental.ml.BasicKNearestProcessorAlternative` | `KNN`, `KNN2` |
| E9.2 | `com.merlab.signals.ml.GaussianNaiveBayesProcessor`<br>`com.merlab.signals.ml.GaussianNaiveBayesTrainer` | `GaussianNB` |
| E9.3 | `com.merlab.signals.ml.MultinomialNaiveBayesProcessor`<br>`com.merlab.signals.ml.MultinomialNaiveBayesTrainer` | `MultinomialNB` |
| E9.4 | `com.merlab.signals.ml.DecisionTreeProcessor`<br>`com.merlab.signals.ml.DecisionTreeTrainer` | `DecisionTree` |
| E9.5 | `com.merlab.signals.ml.ConditionalDecisionTreeProcessor`<br>`com.merlab.signals.ml.ConditionalDecisionTreeTrainer` | `ConditionalTree` |
| E9.6 | `com.merlab.signals.ml.RandomForestProcessor`<br>`com.merlab.signals.ml.RandomForestTrainer` | `RandomForest` |
| E9.7 | `com.merlab.signals.ml.AdaBoostProcessor`<br>`com.merlab.signals.ml.AdaBoostTrainer` | `AdaBoost` |
| E9.8 | `com.merlab.signals.ml.GradientBoostingProcessor` | `GradientBoosting` |
| E9.9 | `com.merlab.signals.ml.LinearSVMProcessor` | `LinearSVM` |
| E9.10 | `com.merlab.signals.ml.PolynomialSVMProcessor`<br>`com.merlab.signals.ml.RBFSVMProcessor` | `PolynomialSVM`, `RBFSVM` |
| E9.11 | `com.merlab.signals.ml.LearningVectorQuantizationProcessor` | `LVQ` |
| E9.12 | `com.merlab.signals.ml.BayesianNetworkProcessor` | `BayesianNetwork` |

## E10 · Agrupar y reducir dimensiones

| Paso | Clases públicas | Demos |
|---|---|---|
| E10.1 | `com.merlab.signals.ml.KMediansProcessor2` | `KMedians` |
| E10.2 | `com.merlab.signals.ml.HierarchicalClusteringProcessor` | `Hierarchical2` |
| E10.3 | `com.merlab.signals.ml.SOMProcessor2` | `SOM` |
| E10.4 | `com.merlab.signals.ml.AdaptiveResonanceTheoryProcessor` | `ART` |
| E10.5 | `com.merlab.signals.ml.PcaTransformer`<br>`com.merlab.signals.ml.Pca2DTransformer` | `Pca2D`, `PCA` |
| E10.6 | `com.merlab.signals.ml.TsneTransformer`<br>`com.merlab.signals.experimental.ml.Fixed2DTsneAlternative` | `TSNE` |

## E11 · Asociación, recomendación, optimización y refuerzo

| Paso | Clases públicas | Demos |
|---|---|---|
| E11.1 | `com.merlab.signals.ml.AprioriProcessor` | `APRIORI` |
| E11.2 | `com.merlab.signals.ml.EclatProcessor` | `ECLAT` |
| E11.3 | `com.merlab.signals.ml.UserBasedCollaborativeFilteringProcessor`<br>`com.merlab.signals.ml.ItemBasedCollaborativeFilteringProcessor` | `USERCF`, `ITEMCF` |
| E11.4 | `com.merlab.signals.ml.GeneticAlgorithmProcessor` | `GENETIC` |
| E11.5 | `com.merlab.signals.ml.SimulatedAnnealingProcessor` | `ANNEALING` |
| E11.6 | `com.merlab.signals.ml.TabularQLearningProcessor` | `QLearning` |
| E11.7 | `com.merlab.signals.ml.DQNProcessor` | `DQN` |

## E12 · Series temporales

| Paso | Clases públicas | Demos |
|---|---|---|
| E12.1 | `com.merlab.signals.ml.Arima110Processor` | `ARIMA110` |
| E12.2 | `com.merlab.signals.ml.ProphetStyleProcessor` | `ProphetStyle` |
| E12.3 | `com.merlab.signals.ml.TemporalConvolutionalNetworkProcessor` | `TCN` |
| E12.4 | `com.merlab.signals.ml.Conv1DProcessor` | `CONV1D` |

## E13 · Redes recurrentes

| Paso | Clases públicas | Demos |
|---|---|---|
| E13.1 | `com.merlab.signals.nn.processor.ElmanRNNProcessor`<br>`com.merlab.signals.nn.trainer.ElmanRNNTrainer` | `ElmanRNN` |
| E13.2 | `com.merlab.signals.nn.processor.LSTMProcessor`<br>`com.merlab.signals.nn.trainer.LSTMTrainer` | `LSTM` |
| E13.3 | `com.merlab.signals.nn.processor.GRUProcessor`<br>`com.merlab.signals.nn.trainer.GRUTrainer` | `GRU` |
| E13.4 | `com.merlab.signals.nn.processor.BidirectionalRNNProcessor`<br>`com.merlab.signals.nn.trainer.BidirectionalRNNTrainer` | `BIRNN` |
| E13.5 | `com.merlab.signals.nn.processor.BidirectionalLSTMProcessor`<br>`com.merlab.signals.nn.trainer.BidirectionalLSTMTrainer` | `BILSTM` |
| E13.6 | `com.merlab.signals.nn.processor.ClockworkRNNProcessor`<br>`com.merlab.signals.nn.trainer.ClockworkRNNTrainer` | `CLOCKWORKRNN` |
| E13.7 | `com.merlab.signals.ml.ReservoirComputingProcessor` | `ESN` |
| E13.8 | `com.merlab.signals.ml.ExtremeLearningMachineProcessor`<br>`com.merlab.signals.ml.RBFNetworkProcessor` | `RBF`, `ELM` |

## E14 · Modelos de espacio de estados

| Paso | Clases públicas | Demos |
|---|---|---|
| E14.1 | `com.merlab.signals.ml.StateSpaceSequenceProcessor`<br>`com.merlab.signals.ml.StateSpaceSequenceTrainer` | `STATE_SPACE` |
| E14.2 | `com.merlab.signals.nn.processor.S4Processor` | `S4` |
| E14.3 | `com.merlab.signals.nn.processor.S5Processor` | `S5` |
| E14.4 | `com.merlab.signals.ml.MambaSequenceProcessor`<br>`com.merlab.signals.ml.MambaSequenceTrainer` | `MAMBA_SEQUENCE` |
| E14.5 | `com.merlab.signals.nn.processor.MambaProcessor`<br>`com.merlab.signals.nn.processor.Mamba2Processor` | `MAMBA`, `MAMBA2` |
| E14.6 | `com.merlab.signals.nn.processor.GatedStateSpaceProcessor` | `GATED_STATE_SPACE` |
| E14.7 | `com.merlab.signals.nn.processor.HyenaProcessor` | `HYENA` |
| E14.8 | `com.merlab.signals.nn.processor.RetNetProcessor`<br>`com.merlab.signals.nn.processor.RWKVProcessor` | `RETNET`, `RWKV` |
| E14.9 | `com.merlab.signals.nn.processor.TransformerSSMHybridProcessor` | `TRANSFORMER_SSM_HYBRID` |

## E15 · Redes con memoria y redes de energía

| Paso | Clases públicas | Demos |
|---|---|---|
| E15.1 | `com.merlab.signals.ml.HopfieldProcessor` | `Hopfield` |
| E15.2 | `com.merlab.signals.ml.BoltzmannMachineProcessor`<br>`com.merlab.signals.ml.RestrictedBoltzmannMachineProcessor` | `BOLTZMANN`, `RBM` |
| E15.3 | `com.merlab.signals.ml.DeepBeliefNetworkProcessor`<br>`com.merlab.signals.ml.DeepBoltzmannMachineProcessor` | `DBN`, `DBM` |
| E15.4 | `com.merlab.signals.ml.MemoryNetworkProcessor`<br>`com.merlab.signals.ml.EndToEndMemoryNetworkProcessor` | `MEMORY_NETWORK`, `E2E_MEMORY_NETWORK` |
| E15.5 | `com.merlab.signals.nn.processor.NeuralTuringMachineProcessor`<br>`com.merlab.signals.nn.trainer.NeuralTuringMachineTrainer` | `NTM` |
| E15.6 | `com.merlab.signals.nn.processor.DifferentiableComputerProcessor`<br>`com.merlab.signals.nn.trainer.DifferentiableComputerTrainer` | `DCOMPUTER` |

## E16 · Texto y modelos de lenguaje

| Paso | Clases públicas | Demos |
|---|---|---|
| E16.1 | `com.merlab.signals.ml.TokenVocabulary`<br>`com.merlab.signals.ml.BagOfWordsProcessor` | `BOW` |
| E16.2 | `com.merlab.signals.ml.Word2VecProcessor` | `WORD2VEC` |
| E16.3 | `com.merlab.signals.ml.MiniGPTProcessor` | `MiniGPT` |
| E16.4 | `com.merlab.signals.ml.GPT2Processor` | `GPT2` |
| E16.5 | `com.merlab.signals.ml.BERTProcessor` | `BERT` |
| E16.6 | `com.merlab.signals.ml.T5Processor` | `T5` |
| E16.7 | `com.merlab.signals.llm.manager.LLMConfig`<br>`com.merlab.signals.llm.manager.LLMManager`<br>`com.merlab.signals.llm.loader.LLMModelLoader`<br>`com.merlab.signals.llm.loader.MiniLLMLoader`<br>`com.merlab.signals.llm.model.LLMRequest`<br>`com.merlab.signals.llm.model.LLMRequestSimple`<br>`com.merlab.signals.llm.model.LLMResponse` | `MINI_LLM`, `LLMExampleDemo*`, `LLMExampleDemo2*`, `LLMExampleDemo3*` |
| E16.8 | `com.merlab.signals.llm.loader.LlamaCppLoader` | `TestDLL` |

## E17 · Atención y Transformers

| Paso | Clases públicas | Demos |
|---|---|---|
| E17.1 | `com.merlab.signals.ml.SelfAttentionProcessor` | `SELFATTENTION` |
| E17.2 | `com.merlab.signals.ml.AttentionNetworkProcessor` | `ATTENTION` |
| E17.3 | `com.merlab.signals.ml.TransformerProcessor` | `TRANSFORMER` |
| E17.4 | `com.merlab.signals.ml.EncoderTransformerProcessor` | `ENCODER_TRANSFORMER` |
| E17.5 | `com.merlab.signals.ml.DecoderTransformerProcessor` | `DECODER_TRANSFORMER` |
| E17.6 | `com.merlab.signals.ml.EncoderDecoderTransformerProcessor` | `ENCDEC_TRANSFORMER` |
| E17.7 | `com.merlab.signals.ml.LongformerProcessor` | `LONGFORMER` |
| E17.8 | `com.merlab.signals.ml.ReformerProcessor` | `REFORMER` |
| E17.9 | `com.merlab.signals.ml.PerformerProcessor` | `PERFORMER` |
| E17.10 | `com.merlab.signals.ml.PerceiverProcessor` | `PERCEIVER` |
| E17.11 | `com.merlab.signals.ml.PerceiverIOProcessor` | `PERCEIVER_IO` |
| E17.12 | `com.merlab.signals.ml.MixtureOfExpertsProcessor`<br>`com.merlab.signals.ml.TrainableMixtureOfExpertsProcessor`<br>`com.merlab.signals.ml.TrainableMixtureOfExpertsTrainer` | `MOE_TRANSFORMER`, `MOE` |
| E17.13 | `com.merlab.signals.ml.MoETransformerProcessor` | — |

## E18 · Imagen: redes convolucionales

| Paso | Clases públicas | Demos |
|---|---|---|
| E18.1 | `com.merlab.signals.ml.ConvolutionalNeuralNetworkProcessor` | `CNN1D` |
| E18.2 | `com.merlab.signals.ml.LeNetProcessor` | `LENET` |
| E18.3 | `com.merlab.signals.ml.AlexNetProcessor` | `ALEXNET` |
| E18.4 | `com.merlab.signals.ml.VGGProcessor` | `VGG` |
| E18.5 | `com.merlab.signals.ml.InceptionProcessor` | `INCEPTION` |
| E18.6 | `com.merlab.signals.ml.ResNetProcessor` | `RESNET` |
| E18.7 | `com.merlab.signals.ml.DenseNetProcessor` | `DENSENET` |
| E18.8 | `com.merlab.signals.ml.XceptionProcessor` | `XCEPTION` |
| E18.9 | `com.merlab.signals.ml.MobileNetProcessor` | `MOBILENET` |
| E18.10 | `com.merlab.signals.ml.ShuffleNetProcessor` | `SHUFFLENET` |
| E18.11 | `com.merlab.signals.ml.EfficientNetProcessor` | `EFFICIENTNET` |
| E18.12 | `com.merlab.signals.ml.ConvNeXtProcessor` | `CONVNEXT` |

## E19 · Imagen: segmentar, detectar y Vision Transformers

| Paso | Clases públicas | Demos |
|---|---|---|
| E19.1 | `com.merlab.signals.ml.UNetProcessor` | `UNET` |
| E19.2 | `com.merlab.signals.ml.FullyConvolutionalNetworkProcessor` | `FCN` |
| E19.3 | `com.merlab.signals.ml.RCNNProcessor` | `RCNN` |
| E19.4 | `com.merlab.signals.ml.FastRCNNProcessor` | `FASTRCNN` |
| E19.5 | `com.merlab.signals.ml.FasterRCNNProcessor` | `FASTERRCNN` |
| E19.6 | `com.merlab.signals.ml.MaskRCNNProcessor` | `MASKRCNN` |
| E19.7 | `com.merlab.signals.ml.VisionTransformerProcessor` | `VIT` |
| E19.8 | `com.merlab.signals.ml.SwinTransformerProcessor` | `SWIN` |
| E19.9 | `com.merlab.signals.ml.DeiTProcessor` | `DEIT` |

## E20 · Autoencoders

| Paso | Clases públicas | Demos |
|---|---|---|
| E20.1 | `com.merlab.signals.ml.SparseAutoencoderProcessor` | `SPARSEAE` |
| E20.2 | `com.merlab.signals.ml.DenoisingAutoencoderProcessor` | `DENOISINGAE` |
| E20.3 | `com.merlab.signals.ml.ContractiveAutoencoderProcessor` | `CONTRACTIVEAE` |
| E20.4 | `com.merlab.signals.ml.ConvolutionalAutoencoderProcessor` | `CONVAE` |
| E20.5 | `com.merlab.signals.ml.VariationalAutoencoderProcessor` | `VAE` |
| E20.6 | `com.merlab.signals.ml.BetaVariationalAutoencoderProcessor` | `BETAVAE` |
| E20.7 | `com.merlab.signals.ml.VectorQuantizedVAEProcessor` | `VQVAE` |
| E20.8 | `com.merlab.signals.ml.MaskedAutoencoderProcessor` | `MASKEDAE` |

## E21 · GAN

| Paso | Clases públicas | Demos |
|---|---|---|
| E21.1 | `com.merlab.signals.ml.GANGenerator`<br>`com.merlab.signals.ml.GANDiscriminator`<br>`com.merlab.signals.ml.LinearGANGenerator`<br>`com.merlab.signals.ml.LinearGANDiscriminator`<br>`com.merlab.signals.ml.VectorGANTrainer` | `GAN` |
| E21.2 | `com.merlab.signals.ml.ConditionalGANTrainer` | `CGAN` |
| E21.3 | `com.merlab.signals.ml.DeepConvolutionalGANProcessor` | `DCGAN` |
| E21.4 | `com.merlab.signals.ml.WassersteinGANProcessor` | `WGAN` |
| E21.5 | `com.merlab.signals.ml.Pix2PixProcessor` | `PIX2PIX` |
| E21.6 | `com.merlab.signals.ml.CycleGANProcessor` | `CYCLEGAN` |
| E21.7 | `com.merlab.signals.ml.ProgressiveGANProcessor` | `PROGRESSIVEGAN` |
| E21.8 | `com.merlab.signals.ml.StyleGANProcessor` | `STYLEGAN` |
| E21.9 | `com.merlab.signals.ml.BigGANProcessor` | `BIGGAN` |

## E22 · Difusión y otros modelos generativos

| Paso | Clases públicas | Demos |
|---|---|---|
| E22.1 | `com.merlab.signals.ml.DiffusionDenoisingProcessor`<br>`com.merlab.signals.ml.DiffusionDenoiserModel`<br>`com.merlab.signals.ml.DiffusionDenoiserTrainer` | `DIFFUSION` |
| E22.2 | `com.merlab.signals.nn.processor.DDPMProcessor` | `DDPM` |
| E22.3 | `com.merlab.signals.nn.processor.DDIMProcessor` | `DDIM` |
| E22.4 | `com.merlab.signals.nn.processor.ScoreBasedModelProcessor`<br>`com.merlab.signals.nn.processor.ScoreBasedSDEProcessor` | `SCORE_BASED`, `SCORE_BASED_SDE` |
| E22.5 | `com.merlab.signals.nn.processor.LatentDiffusionProcessor` | `LATENT_DIFFUSION` |
| E22.6 | `com.merlab.signals.nn.processor.ConditionalDiffusionProcessor` | `CONDITIONAL_DIFFUSION` |
| E22.7 | `com.merlab.signals.nn.processor.DiffusionTransformerProcessor` | `DIFFUSION_TRANSFORMER` |
| E22.8 | `com.merlab.signals.nn.processor.ConsistencyModelProcessor` | `CONSISTENCY_MODEL` |
| E22.9 | `com.merlab.signals.nn.processor.RectifiedFlowProcessor` | `RECTIFIED_FLOW` |
| E22.10 | `com.merlab.signals.nn.processor.SchrodingerBridgeProcessor` | `SCHRODINGER_BRIDGE` |
| E22.11 | `com.merlab.signals.ml.NormalizingFlowProcessor`<br>`com.merlab.signals.ml.NADEProcessor` | `FLOW`, `NADE` |
| E22.12 | `com.merlab.signals.ml.PixelCNNProcessor`<br>`com.merlab.signals.ml.PixelCNNTrainer` | `PIXELCNN` |
| E22.13 | `com.merlab.signals.ml.PixelRNNProcessor`<br>`com.merlab.signals.ml.PixelRNNTrainer` | `PIXELRNN` |

## E23 · Grafos: capas y operaciones

| Paso | Clases públicas | Demos |
|---|---|---|
| E23.1 | `com.merlab.signals.ml.GraphDataSet` | `GRAPHDATASET` |
| E23.2 | `com.merlab.signals.ml.MessagePassingProcessor`<br>`com.merlab.signals.ml.GraphNeuralNetworkProcessor` | `MESSAGEPASSING`, `GNN` |
| E23.3 | `com.merlab.signals.ml.GraphConvolutionProcessor`<br>`com.merlab.signals.ml.GraphSAGEProcessor` | `GCN_LAYER`, `GRAPHSAGE` |
| E23.4 | `com.merlab.signals.ml.GraphAttentionProcessor`<br>`com.merlab.signals.ml.GraphIsomorphismProcessor` | `GAT`, `GIN` |
| E23.5 | `com.merlab.signals.ml.GraphMeanPoolingProcessor`<br>`com.merlab.signals.ml.GraphPoolingProcessor` | `GRAPHMEAN`, `GRAPHPOOLING` |
| E23.6 | `com.merlab.signals.ml.GraphEdgeScoreProcessor`<br>`com.merlab.signals.ml.GraphEdgeThresholdProcessor` | `GRAPH-EDGES`, `GRAPH-THRESHOLD` |

## E24 · Grafos: redes completas

| Paso | Clases públicas | Demos |
|---|---|---|
| E24.1 | `com.merlab.signals.ml.GraphConvolutionalNetworkProcessor`<br>`com.merlab.signals.ml.GraphConvolutionalNetworkTrainer` | `GCN` |
| E24.2 | `com.merlab.signals.ml.GraphSAGENetworkProcessor`<br>`com.merlab.signals.ml.GraphSAGENetworkTrainer` | `GRAPHSAGE_NET` |
| E24.3 | `com.merlab.signals.ml.GraphAttentionNetworkProcessor`<br>`com.merlab.signals.ml.GraphAttentionNetworkTrainer` | `GAT_NET` |
| E24.4 | `com.merlab.signals.ml.GraphIsomorphismNetworkProcessor`<br>`com.merlab.signals.ml.GraphIsomorphismNetworkTrainer` | `GIN_NET` |
| E24.5 | `com.merlab.signals.ml.GraphFeatureAutoencoderProcessor`<br>`com.merlab.signals.ml.GraphFeatureAutoencoderTrainer` | `GRAPH-AE` |
| E24.6 | `com.merlab.signals.ml.GraphVariationalAutoencoderProcessor`<br>`com.merlab.signals.ml.GraphVariationalAutoencoderTrainer` | `GRAPH-VAE` |
| E24.7 | `com.merlab.signals.ml.GraphTransformerProcessor`<br>`com.merlab.signals.ml.GraphTransformerTrainer` | `GRAPH-TRANSFORMER` |
| E24.8 | `com.merlab.signals.ml.GraphFoundationProcessor`<br>`com.merlab.signals.ml.GraphFoundationTrainer` | `GRAPH-FOUNDATION` |
| E24.9 | `com.merlab.signals.ml.GatedGraphNeuralNetworkProcessor` | `GGNN` |
| E24.10 | `com.merlab.signals.ml.RelationalGraphConvolutionProcessor`<br>`com.merlab.signals.ml.HeterogeneousGraphNeuralNetworkProcessor` | `RGCN`, `HETERO_GNN` |
| E24.11 | `com.merlab.signals.ml.TemporalGraphNeuralNetworkProcessor` | `TEMPORAL_GNN` |
| E24.12 | `com.merlab.signals.ml.GraphNeuralODEProcessor`<br>`com.merlab.signals.ml.GraphNeuralODETrainer` | `GRAPH_NEURAL_ODE` |
| E24.13 | `com.merlab.signals.ml.MultimodalGraphNeuralNetworkProcessor` | `MULTIMODAL_GNN` |

## E25 · Geometría y nubes de puntos

| Paso | Clases públicas | Demos |
|---|---|---|
| E25.1 | `com.merlab.signals.ml.PointNetProcessor` | `POINTNET` |
| E25.2 | `com.merlab.signals.ml.PointNetPlusPlusProcessor` | `POINTNET_PLUS_PLUS` |
| E25.3 | `com.merlab.signals.ml.GeometricDeepLearningProcessor`<br>`com.merlab.signals.ml.EquivariantNeuralNetworkProcessor` | `GEOMETRIC_DL`, `EQUIVARIANT_NN` |
| E25.4 | `com.merlab.signals.ml.EGNNProcessor` | `EGNN` |
| E25.5 | `com.merlab.signals.ml.SE3TransformerProcessor` | `SE3_TRANSFORMER` |
| E25.6 | `com.merlab.signals.ml.TensorFieldNetworkProcessor` | `TENSOR_FIELD_NET` |
| E25.7 | `com.merlab.signals.ml.MeshDataSet`<br>`com.merlab.signals.ml.MeshNeuralNetworkProcessor` | `MESH_NN` |

## E26 · Ciencia y física

| Paso | Clases públicas | Demos |
|---|---|---|
| E26.1 | `com.merlab.signals.ml.NeuralODEProcessor`<br>`com.merlab.signals.ml.NeuralODETrainer` | `NEURALODE` |
| E26.2 | `com.merlab.signals.ml.NeuralCDEProcessor` | `NEURAL_CDE` |
| E26.3 | `com.merlab.signals.ml.HamiltonianNeuralNetworkProcessor` | `HAMILTONIAN_NN` |
| E26.4 | `com.merlab.signals.ml.LagrangianNeuralNetworkProcessor` | `LAGRANGIAN_NN` |
| E26.5 | `com.merlab.signals.ml.SymplecticNeuralNetworkProcessor` | `SYMPLECTIC_NN` |
| E26.6 | `com.merlab.signals.ml.DeepONetProcessor` | `DEEPONET` |
| E26.7 | `com.merlab.signals.ml.FourierNeuralOperatorProcessor` | `FNO` |
| E26.8 | `com.merlab.signals.ml.PhysicsResidualProcessor` | `PINN` |
| E26.9 | `com.merlab.signals.ml.PointwiseFunctionOperatorProcessor`<br>`com.merlab.signals.ml.PhysicsInformedOperatorProcessor` | `NEURAL_OPERATOR`, `PHYSICS_OPERATOR` |

## E27 · Redes neuromórficas

| Paso | Clases públicas | Demos |
|---|---|---|
| E27.1 | `com.merlab.signals.ml.LIFNeuronProcessor` | `LIF` |
| E27.2 | `com.merlab.signals.ml.SpikingNeuralNetworkProcessor` | `SNN` |
| E27.3 | `com.merlab.signals.ml.IzhikevichNetworkProcessor` | `IZHIKEVICH` |
| E27.4 | `com.merlab.signals.ml.STDPProcessor` | `STDP` |
| E27.5 | `com.merlab.signals.ml.SurrogateGradientProcessor` | `SURROGATE_GRADIENT` |
| E27.6 | `com.merlab.signals.ml.LiquidStateMachineProcessor` | `LSM` |

## E28 · Comparar, componer y aprender a aprender

| Paso | Clases públicas | Demos |
|---|---|---|
| E28.1 | `com.merlab.signals.nn.processor.SiameseNetworkProcessor` | `SIAMESE_NETWORK` |
| E28.2 | `com.merlab.signals.nn.processor.TripletNetworkProcessor` | `TRIPLET_NETWORK` |
| E28.3 | `com.merlab.signals.nn.processor.RelationNetworkProcessor` | `RELATION_NETWORK` |
| E28.4 | `com.merlab.signals.nn.processor.CapsuleNetworkProcessor` | `CAPSULE_NETWORK` |
| E28.5 | `com.merlab.signals.nn.processor.NeuralModuleNetworkProcessor` | `MODULE_NETWORK` |
| E28.6 | `com.merlab.signals.nn.processor.HypernetworkProcessor` | `HYPERNETWORK` |
| E28.7 | `com.merlab.signals.nn.processor.MetaLearningNetworkProcessor` | `META_LEARNING_NETWORK` |
| E28.8 | `com.merlab.signals.nn.processor.NASGeneratedNetworkProcessor` | `NAS_GENERATED_NETWORK` |
| E28.9 | `com.merlab.signals.ml.KANFunctionLayerProcessor`<br>`com.merlab.signals.ml.KANFunctionLayerTrainer` | `KAN` |

## E29 · Multimodal

| Paso | Clases públicas | Demos |
|---|---|---|
| E29.1 | `com.merlab.signals.nn.processor.MultimodalProcessor` | `MULTIMODAL` |
| E29.2 | `com.merlab.signals.nn.processor.MultimodalTransformerProcessor` | `MULTIMODAL_TRANSFORMER` |
| E29.3 | `com.merlab.signals.nn.processor.VisionLanguageProcessor` | `VISION_LANGUAGE` |
| E29.4 | `com.merlab.signals.nn.processor.VisionLanguageTransformerProcessor` | `VISION_LANGUAGE_TRANSFORMER` |
| E29.5 | `com.merlab.signals.nn.processor.ContrastiveVisionLanguageProcessor` | `CONTRASTIVE_VISION_LANGUAGE` |
| E29.6 | `com.merlab.signals.nn.processor.ClipStyleProcessor` | `CLIP_STYLE` |
| E29.7 | `com.merlab.signals.nn.processor.ImageTextEncoderDecoderProcessor` | `IMAGE_TEXT_ENCODER_DECODER` |
| E29.8 | `com.merlab.signals.nn.processor.AudioLanguageProcessor` | `AUDIO_LANGUAGE` |
| E29.9 | `com.merlab.signals.nn.processor.SpeechLanguageProcessor` | `SPEECH_LANGUAGE` |
| E29.10 | `com.merlab.signals.nn.processor.VideoLanguageProcessor` | `VIDEO_LANGUAGE` |
| E29.11 | `com.merlab.signals.nn.processor.MultimodalLLMBoundaryProcessor` | `MULTIMODAL_LLM_BOUNDARY` |
| E29.12 | `com.merlab.signals.ml.MultimodalMixtureOfExpertsProcessor` | `MULTIMODAL_MOE` |

## E30 · Modelos fundacionales y modelos del mundo

| Paso | Clases públicas | Demos |
|---|---|---|
| E30.1 | `com.merlab.signals.llm.model.FoundationModelProcessor` | `FOUNDATION_MODEL` |
| E30.2 | `com.merlab.signals.llm.model.RetrievalAugmentedProcessor` | `RAG` |
| E30.3 | `com.merlab.signals.nn.processor.LargeMultimodalModelProcessor` | `LARGE_MULTIMODAL_MODEL` |
| E30.4 | `com.merlab.signals.nn.processor.VisionLanguageActionProcessor` | `VISION_LANGUAGE_ACTION` |
| E30.5 | `com.merlab.signals.ml.EmbodiedNeuralArchitectureProcessor` | `EMBODIED_NN` |
| E30.6 | `com.merlab.signals.ml.WorldModelProcessor` | `WORLD_MODEL` |
| E30.7 | `com.merlab.signals.ml.NeuralWorldModelProcessor` | `NEURAL_WORLD_MODEL` |
| E30.8 | `com.merlab.signals.ml.MultimodalWorldModelProcessor` | `MULTIMODAL_WORLD_MODEL` |

## E31 · Frontera

| Paso | Clases públicas | Demos |
|---|---|---|
| E31.1 | `com.merlab.signals.ml.NeuralCellularAutomataProcessor` | `NEURAL_CELLULAR_AUTOMATA` |
| E31.2 | `com.merlab.signals.ml.ImplicitNeuralRepresentationProcessor` | `IMPLICIT_NN` |
| E31.3 | `com.merlab.signals.ml.NeuralRadianceFieldProcessor` | `NERF` |
| E31.4 | `com.merlab.signals.ml.GaussianNeuralRepresentationProcessor` | `GAUSSIAN_NN` |
| E31.5 | `com.merlab.signals.ml.NeuralFieldProcessor` | `NEURAL_FIELD` |
| E31.6 | `com.merlab.signals.ml.LiquidNeuralNetworkProcessor` | `LIQUID_NN` |
| E31.7 | `com.merlab.signals.ml.LiquidTimeConstantNetworkProcessor` | `LTC_NN` |
| E31.8 | `com.merlab.signals.ml.LiquidNeuralODEProcessor` | `LIQUID_NEURAL_ODE` |
| E31.9 | `com.merlab.signals.ml.NeuralAlgorithmicReasoningProcessor` | `NEURAL_ALGO_REASONING` |
| E31.10 | `com.merlab.signals.ml.NeuroSymbolicNetworkProcessor` | `NEURO_SYMBOLIC_NN` |
| E31.11 | `com.merlab.signals.ml.NeuralSymbolicReasoningProcessor` | `NEURAL_SYMBOLIC_REASONING` |
| E31.12 | `com.merlab.signals.ml.DifferentiableProgramProcessor` | `DIFFERENTIABLE_PROGRAM` |
| E31.13 | `com.merlab.signals.ml.DeepEquilibriumProcessor` | `DEEP_EQUILIBRIUM` |

## E32 · Demos completas y cierre

| Paso | Clases públicas | Demos |
|---|---|---|
| E32.1 | — | `RPNStack`, `PrintHelp`, `ChartExample*`, `DatabaseExample*`, `PipelineExample*`, `SignalGeneratorExample*`, `LogisticRegressionSimpleExample2Alternative*`, `DataSetPersistenceExample*`, `DataSetPersistenceExample2*`, `LogicGateScatterExample*` |
