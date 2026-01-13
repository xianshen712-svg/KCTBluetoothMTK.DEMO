const express = require('express');
const router = express.Router();
const { 
    createSOSEvent, 
    cancelSOSEvent, 
    getSOSEventsByDevice, 
    updateSOSEventStatus 
} = require('../controllers/ectController');
const auth = require('../middleware/auth');

// @route   POST api/ect/send-ect-text
// @desc    Send ECT additional text to device
// @access  Private
router.post('/send-ect-text', auth, async (req, res) => {
    try {
        const { deviceId, additionalText } = req.body;
        
        if (!deviceId || !additionalText) {
            return res.status(400).json({ msg: 'Device ID and additional text are required' });
        }

        const result = await createSOSEvent({
            deviceId,
            userId: req.user.id,
            eventType: 'ect_request',
            additionalText
        });

        res.json(result);
    } catch (err) {
        console.error(err.message);
        res.status(500).send('Server Error');
    }
});

// @route   POST api/ect/cancel-sos
// @desc    Cancel SOS/ECT event
// @access  Private
router.post('/cancel-sos', auth, async (req, res) => {
    try {
        const { deviceId } = req.body;
        
        if (!deviceId) {
            return res.status(400).json({ msg: 'Device ID is required' });
        }

        const result = await cancelSOSEvent({
            deviceId,
            userId: req.user.id,
            eventType: 'sos_cancel'
        });

        res.json(result);
    } catch (err) {
        console.error(err.message);
        res.status(500).send('Server Error');
    }
});

// @route   GET api/ect/events/:deviceId
// @desc    Get SOS events by device ID
// @access  Private
router.get('/events/:deviceId', auth, async (req, res) => {
    try {
        const { deviceId } = req.params;
        
        const events = await getSOSEventsByDevice(deviceId, req.user.id);
        res.json(events);
    } catch (err) {
        console.error(err.message);
        res.status(500).send('Server Error');
    }
});

// @route   PUT api/ect/event/:id/status
// @desc    Update SOS event status
// @access  Private
router.put('/event/:id/status', auth, async (req, res) => {
    try {
        const { id } = req.params;
        const { status } = req.body;
        
        if (!status) {
            return res.status(400).json({ msg: 'Status is required' });
        }

        const result = await updateSOSEventStatus(id, status);
        res.json(result);
    } catch (err) {
        console.error(err.message);
        res.status(500).send('Server Error');
    }
});

module.exports = router;