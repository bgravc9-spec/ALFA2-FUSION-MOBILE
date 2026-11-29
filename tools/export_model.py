"""Optional export on a computer: pip install ultralytics onnx; use a model you are allowed to use."""
import argparse
from ultralytics import YOLO
p=argparse.ArgumentParser(description=__doc__)
p.add_argument('weights');a=p.parse_args()
YOLO(a.weights).export(format='onnx',imgsz=640,batch=1,dynamic=False,half=False,nms=False,opset=12)
